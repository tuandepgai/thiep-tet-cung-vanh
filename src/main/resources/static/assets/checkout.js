(() => {
    const byId = id => document.getElementById(id);
    const cartDialog = byId('checkout-cart');
    const paymentDialog = byId('checkout-payment');
    const successDialog = byId('checkout-success');
    const form = byId('checkout-form');
    const status = byId('checkout-status');
    const warning = byId('checkout-warning');
    const confirm = byId('checkout-confirm');
    const login = byId('checkout-login');
    const closePayment = paymentDialog.querySelector('form[method="dialog"] button');
    const photo = byId('checkout-photo');
    const printName = byId('checkout-name');
    const currency = new Intl.NumberFormat('vi-VN');
    const money = value => currency.format(value) + 'đ';
    const storageKey = 'thiep-tet-cart';
    let cart = [];
    let quote;
    let selection;
    let fromCart;
    let requestId;
    let previewUrl;
    let toastTimer;
    let quoteVersion = 0;
    let balanceVersion = 0;
    let submitting = false;

    const requiredFields = new Map([
        [photo, () => {
            const file = photo.files[0];
            if (!file) return 'Bạn chưa chọn ảnh chân dung.';
            const supported = file.type ? ['image/jpeg', 'image/png'].includes(file.type)
                : /\.(jpe?g|png)$/i.test(file.name);
            if (!supported || !file.size || file.size > 5 * 1024 * 1024) {
                return 'Chọn ảnh JPG hoặc PNG hợp lệ, tối đa 5 MB.';
            }
            return '';
        }],
        [printName, () => {
            const name = printName.value.trim();
            if (!name) return 'Bạn chưa nhập tên in trên thiệp.';
            return Array.from(name).length > 24 ? 'Tên in trên thiệp dài tối đa 24 ký tự.' : '';
        }],
        [byId('checkout-age'), field => field.checked ? '' : 'Bạn cần xác nhận đã đủ 18 tuổi.'],
        [byId('checkout-image-consent'), field => field.checked ? '' : 'Bạn cần đồng ý cho dùng ảnh để vẽ thiệp.'],
        [byId('checkout-guardian'), field => field.checked ? '' : 'Bạn cần xác nhận đã được phụ huynh đồng ý.']
    ]);

    function showWarning(message) {
        warning.textContent = message;
        warning.hidden = !message;
    }

    function showFieldError(field, message) {
        const detail = byId(field.id + '-error');
        detail.textContent = message;
        detail.hidden = !message;
        if (message) field.setAttribute('aria-invalid', 'true');
        else field.removeAttribute('aria-invalid');
    }

    function validatePayment() {
        let firstInvalid;
        for (const [field, getError] of requiredFields) {
            const message = getError(field);
            showFieldError(field, message);
            if (message && !firstInvalid) firstInvalid = field;
        }
        if (!firstInvalid) return true;
        showWarning('Vui lòng bổ sung các mục được đánh dấu trước khi thanh toán.');
        firstInvalid.focus();
        return false;
    }

    try {
        const stored = JSON.parse(sessionStorage.getItem(storageKey));
        if (Array.isArray(stored)) cart = stored.slice(0, 20);
    } catch {}

    function updateCart() {
        const badge = byId('cbadge');
        badge.hidden = !cart.length;
        badge.textContent = cart.length;
        try { sessionStorage.setItem(storageKey, JSON.stringify(cart)); } catch {}
    }

    function showToast(message) {
        const box = byId('checkout-toast');
        box.textContent = message;
        box.style.display = 'block';
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => { box.style.display = 'none'; }, 2600);
    }

    function showReceipt(receipt) {
        byId('checkout-success-order').querySelector('span').textContent = receipt.orderId;
        byId('checkout-success-amount').textContent = money(receipt.totalVnd);
        byId('checkout-success-balance').textContent = money(receipt.balanceVnd);
        const cards = receipt.cards.map(card => {
            const row = document.createElement('li');
            const title = document.createElement('strong');
            const tier = document.createElement('small');
            title.textContent = card.sceneTitle || card.sceneCode;
            tier.textContent = 'Gói ' + card.packageCode + 'k · ' + card.stars + ' sao';
            row.append(title, tier);
            return row;
        });
        byId('checkout-success-cards').replaceChildren(...cards);
        if (!successDialog.open) successDialog.showModal();
    }

    function showCart() {
        const rows = cart.map((item, index) => {
            const row = document.createElement('li');
            const name = document.createElement('span');
            const details = document.createElement('small');
            const remove = document.createElement('button');
            name.textContent = item.title;
            details.textContent = 'Gói ' + item.packageCode + 'k';
            name.append(details);
            remove.type = 'button';
            remove.textContent = '×';
            remove.setAttribute('aria-label', 'Xóa ' + item.title);
            remove.addEventListener('click', () => {
                cart.splice(index, 1);
                updateCart();
                showCart();
            });
            row.append(name, remove);
            return row;
        });
        byId('checkout-cart-items').replaceChildren(...rows);
        byId('checkout-cart-empty').hidden = Boolean(rows.length);
        byId('checkout-cart-buy').hidden = !rows.length;
        if (!cartDialog.open) cartDialog.showModal();
    }

    async function post(path, body) {
        const csrfResponse = await fetch('/api/auth/csrf', {cache: 'no-store'});
        if (!csrfResponse.ok) throw new Error('Chưa kết nối được với thanh toán.');
        const csrf = await csrfResponse.json();
        const headers = {[csrf.headerName]: csrf.token};
        if (!(body instanceof FormData)) headers['Content-Type'] = 'application/json';
        return fetch('/api/checkout/' + path, {method: 'POST', headers, body});
    }

    function setWalletBalance(balance) {
        byId('bal').textContent = money(balance);
    }

    async function openPayment(items, useCart) {
        if (paymentDialog.open) return;
        const version = ++quoteVersion;
        fromCart = useCart;
        selection = items.map(({packageCode, sceneCode}) => ({packageCode, sceneCode}));
        requestId = crypto.randomUUID();
        quote = undefined;
        form.reset();
        showWarning('');
        for (const field of requiredFields.keys()) showFieldError(field, '');
        form.hidden = true;
        login.hidden = true;
        byId('checkout-topup').hidden = true;
        status.textContent = 'Đang tính tổng tiền…';
        paymentDialog.showModal();
        try {
            const response = await post('quote', JSON.stringify(selection));
            if (version !== quoteVersion || !paymentDialog.open) return;
            if (response.status === 401) {
                status.textContent = 'Bạn cần đăng nhập để thanh toán.';
                login.hidden = false;
                return;
            }
            const data = await response.json();
            if (!response.ok) throw new Error(data.detail || 'Chưa tính được giá thanh toán.');
            if (version !== quoteVersion || !paymentDialog.open) return;
            quote = data;
            byId('checkout-quote-lines').replaceChildren(...data.items.map(item => {
                const row = document.createElement('li');
                const title = document.createElement('span');
                const price = document.createElement('b');
                title.textContent = item.title;
                price.textContent = money(item.priceVnd);
                row.append(title, price);
                return row;
            }));
            byId('checkout-total').textContent = money(data.totalVnd);
            byId('checkout-balance').textContent = money(data.balanceVnd);
            setWalletBalance(data.balanceVnd);
            status.textContent = !data.walletAvailable ? 'Chưa mở thu tiền vì bước xác minh ảnh chưa khả dụng.'
                : data.balanceVnd < data.totalVnd ? 'Số dư chưa đủ để thanh toán.' : '';
            confirm.disabled = !data.walletAvailable || data.balanceVnd < data.totalVnd;
            byId('checkout-topup').hidden = data.balanceVnd >= data.totalVnd;
            form.hidden = false;
        } catch (error) {
            if (version === quoteVersion && paymentDialog.open) status.textContent = error.message;
        }
    }

    window.addEventListener('checkout:selection', ({detail}) => {
        if (detail.action === 'buy') {
            openPayment([detail.item], false);
        } else if (cart.length >= 20) {
            showToast('Giỏ hàng chứa tối đa 20 thiệp.');
        } else {
            cart.push(detail.item);
            updateCart();
            showToast('Đã thêm thiệp vào giỏ.');
        }
    });
    byId('cartb').addEventListener('click', showCart);
    byId('checkout-choose').addEventListener('click', () => cartDialog.close());
    byId('checkout-cart-buy').addEventListener('click', () => {
        cartDialog.close();
        openPayment(cart, true);
    });
    login.addEventListener('click', () => {
        paymentDialog.close();
        document.querySelector('#authBox [data-auth="in"]').click();
    });
    byId('checkout-topup').addEventListener('click', () => paymentDialog.close());
    byId('checkout-success-progress').addEventListener('click', () => successDialog.close());

    function clearPhotoPreview() {
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        previewUrl = undefined;
        byId('checkout-preview-photo').hidden = true;
        byId('checkout-preview-photo').removeAttribute('src');
    }

    photo.addEventListener('change', () => {
        clearPhotoPreview();
        if (!photo.files.length) return;
        previewUrl = URL.createObjectURL(photo.files[0]);
        byId('checkout-preview-photo').src = previewUrl;
        byId('checkout-preview-photo').hidden = false;
    });
    form.addEventListener('input', event => {
        requestId = crypto.randomUUID();
        const field = event.target;
        const getError = requiredFields.get(field);
        if (getError && field.hasAttribute('aria-invalid')) showFieldError(field, getError(field));
        if (!form.querySelector('[aria-invalid="true"]')) showWarning('');
    });
    paymentDialog.addEventListener('close', clearPhotoPreview);
    paymentDialog.addEventListener('cancel', event => { if (submitting) event.preventDefault(); });
    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (!quote || confirm.disabled || !validatePayment()) return;
        showWarning('');
        const file = photo.files[0];
        const details = {
            idempotencyKey: requestId, items: selection, expectedTotalVnd: quote.totalVnd,
            printName: printName.value.trim(),
            ageConfirmed: byId('checkout-age').checked,
            imageConsent: byId('checkout-image-consent').checked,
            guardianConsent: byId('checkout-guardian').checked,
            publishConsent: byId('checkout-publish').checked
        };
        const payload = new FormData();
        payload.set('details', new Blob([JSON.stringify(details)], {type: 'application/json'}));
        payload.set('portrait', file);
        const version = quoteVersion;
        submitting = true;
        closePayment.disabled = true;
        confirm.disabled = true;
        const controls = [...form.querySelectorAll('input')];
        controls.forEach(input => { input.disabled = true; });
        try {
            const response = await post('wallet', payload);
            const result = await response.json().catch(() => ({}));
            if (!response.ok) throw new Error(result.detail || 'Chưa thanh toán được.');
            setWalletBalance(result.balanceVnd);
            if (fromCart && version === quoteVersion) {
                cart = [];
                updateCart();
            }
            if (version === quoteVersion) paymentDialog.close();
            showReceipt(result);
            window.dispatchEvent(new Event('checkout:paid'));
        } catch (error) {
            if (version === quoteVersion) {
                showWarning(error.message);
                warning.focus();
            }
        } finally {
            submitting = false;
            closePayment.disabled = false;
            controls.forEach(input => { input.disabled = false; });
            if (version === quoteVersion) confirm.disabled = false;
        }
    });

    window.addEventListener('account:changed', async event => {
        const version = ++balanceVersion;
        if (!event.detail) {
            setWalletBalance(0);
            return;
        }
        try {
            const response = await fetch('/api/checkout/balance', {cache: 'no-store'});
            const data = response.ok ? await response.json() : null;
            if (data && version === balanceVersion) setWalletBalance(data.balanceVnd);
        } catch {}
    });
    updateCart();
})();
