(() => {
    const get = id => document.getElementById(id);
    const content = get('topup-content');
    const status = get('topup-status');
    const actionStatus = get('topup-action-status');
    const form = get('topup-form');
    const pending = get('topup-pending');
    const login = get('topup-login');
    const amount = get('topup-amount');
    const create = get('topup-create');
    const newTopUp = get('topup-new');
    const qrImage = get('topup-qr-image');
    const success = get('topup-success');
    const cardForm = get('scratch-card-form');
    const cardStatus = get('scratch-card-status');
    const cardSubmit = get('scratch-card-submit');
    const cardResult = get('scratch-card-result');
    const currency = new Intl.NumberFormat('vi-VN');
    const date = new Intl.DateTimeFormat('vi-VN', {
        day: '2-digit', month: '2-digit', year: 'numeric', timeZone: 'Asia/Ho_Chi_Minh'
    });
    const time = new Intl.DateTimeFormat('vi-VN', {
        hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Ho_Chi_Minh'
    });
    const money = value => currency.format(value) + 'đ';
    const route = '#nap-tien';
    let selected;
    let requestKey;
    let cardKey;
    let pendingCards = new Map();
    let loadVersion = 0;
    let qrEnabled = false;
    let updating = false;
    let editingAmount = false;
    let renderedHistory;

    const cardMessages = {
        PENDING: ['Đang xác thực thẻ', 'Thẻ đã được gửi. Ví sẽ cập nhật khi đối tác xác nhận.'],
        WRONG_VALUE: ['Sai mệnh giá thẻ', 'Mệnh giá đối tác xác nhận khác mệnh giá bạn chọn. Ví chưa được cộng tiền.'],
        REJECTED: ['Thẻ bị từ chối', 'Vui lòng kiểm tra nhà mạng, số sê-ri và mã thẻ. Ví chưa được cộng tiền.'],
        MAINTENANCE: ['Đối tác đang bảo trì', 'Yêu cầu vẫn đang chờ xác nhận. Vui lòng kiểm tra lịch sử nạp sau.']
    };

    function setBalance(balance) {
        const formatted = money(balance);
        get('topup-balance').textContent = formatted;
        get('bal').textContent = formatted;
    }

    function showSuccess(transaction, balance, message = actionStatus) {
        message.textContent = 'Giao dịch đã cộng ' + money(transaction.amountVnd) + ' vào số dư.';
        if (location.hash !== route || success.open) return;
        get('topup-success-amount').textContent = money(transaction.amountVnd);
        get('topup-success-balance').textContent = money(balance);
        success.showModal();
    }

    function canResume(transaction) {
        return qrEnabled && transaction?.status === 'PENDING' && Boolean(transaction.qr);
    }

    function selectPending(transaction) {
        selected = canResume(transaction) ? transaction : null;
        pending.hidden = !selected || editingAmount;
        form.hidden = !qrEnabled || !pending.hidden;
        const qr = selected?.qr;
        qrImage.hidden = !qr;
        get('topup-qr').hidden = !qr;
        get('topup-qr-owner').hidden = !qr;
        if (selected) {
            get('topup-reference').textContent = selected.reference;
            get('topup-pending-amount').textContent = money(selected.amountVnd);
        }
        if (qr) {
            if (qrImage.getAttribute('src') !== qr.imageUrl) qrImage.src = qr.imageUrl;
            get('topup-qr-name').textContent = qr.accountName;
            get('topup-qr-account').textContent = qr.accountNumber;
            get('topup-qr-bin').textContent = qr.bankBin;
        } else {
            qrImage.removeAttribute('src');
        }
    }

    function renderHistory(transactions) {
        const credited = transactions.filter(transaction => transaction.status === 'CREDITED');
        const waiting = transactions.filter(canResume);
        const history = JSON.stringify([credited, waiting]);
        if (history === renderedHistory) return;
        renderedHistory = history;
        const rows = credited.map(transaction => {
            const row = document.createElement('tr');
            const timestamp = transaction.creditedAt || transaction.createdAt;
            const moment = new Date(timestamp);
            const dateCell = document.createElement('td');
            const dateLabel = document.createElement('time');
            dateLabel.dateTime = timestamp;
            dateLabel.textContent = date.format(moment) + ' ' + time.format(moment);
            dateCell.append(dateLabel);

            const methodCell = document.createElement('td');
            const isQr = transaction.method === 'QR';
            const isCard = transaction.method === 'CARD';
            methodCell.textContent = isQr ? 'Chuyển khoản QR' : isCard ? 'Thẻ cào' : 'Nạp thử';
            const details = document.createElement('small');
            details.textContent = transaction.reference;
            methodCell.append(details);
            const amountCell = document.createElement('td');
            amountCell.textContent = '+' + money(transaction.amountVnd);
            row.append(dateCell, methodCell, amountCell);
            return row;
        });
        get('topup-rows').replaceChildren(...rows);
        get('topup-table').hidden = !rows.length;
        get('topup-empty').hidden = Boolean(rows.length);

        const waitingDetails = get('topup-waiting');
        const waitingItems = waiting.map(transaction => {
            const item = document.createElement('li');
            const button = document.createElement('button');
            button.type = 'button';
            button.className = 'topup-resume';
            button.textContent = money(transaction.amountVnd) + ' · ' + transaction.reference;
            button.addEventListener('click', () => {
                editingAmount = false;
                selectPending(transaction);
                actionStatus.textContent = '';
                waitingDetails.open = false;
                pending.focus();
            });
            item.append(button);
            return item;
        });
        get('topup-waiting-list').replaceChildren(...waitingItems);
        waitingDetails.hidden = !waitingItems.length;
    }

    async function load() {
        const version = ++loadVersion;
        login.hidden = true;
        status.textContent = content.hidden ? 'Đang tải số dư và lịch sử…' : '';
        try {
            const response = await fetch('/api/topups', {cache: 'no-store'});
            if (version !== loadVersion || location.hash !== route) return;
            if (response.status === 401) {
                content.hidden = true;
                selectPending(null);
                pendingCards.clear();
                cardKey = undefined;
                cardForm.reset();
                cardStatus.textContent = '';
                if (cardResult.open) cardResult.close();
                status.textContent = 'Bạn cần đăng nhập để xem số dư và nạp tiền.';
                login.hidden = false;
                return;
            }
            if (!response.ok) throw new Error('Chưa tải được dữ liệu nạp tiền.');
            const page = await response.json();
            if (version !== loadVersion || location.hash !== route) return;
            qrEnabled = page.qrEnabled;
            content.hidden = false;
            get('scratch-card-fields').disabled = !page.scratchCardEnabled;
            get('scratch-card-availability').textContent = page.scratchCardEnabled
                ? 'Ví cộng đủ mệnh giá sau khi đối tác xác nhận thẻ.' : 'Đang chờ kết nối đối tác xử lý thẻ.';
            get('topup-method-status').textContent = qrEnabled
                ? page.qrDemo ? 'Chế độ test. Mô phỏng giao dịch bằng SePay CLI, không chuyển khoản thật.'
                    : 'Quét mã để điền sẵn số tiền và nội dung chuyển khoản. Ví tự cập nhật khi SePay xác nhận.'
                : 'Chuyển khoản QR chưa khả dụng.';
            status.textContent = '';
            setBalance(page.balanceVnd);
            renderHistory(page.transactions);
            const current = page.transactions.find(item => item.reference === selected?.reference);
            if (current?.status === 'CREDITED') {
                editingAmount = true;
                selectPending(null);
                showSuccess(current, page.balanceVnd);
            } else {
                selectPending(current || (!editingAmount && page.transactions.find(canResume)));
            }
            for (const transaction of page.transactions) {
                const previous = pendingCards.get(transaction.reference);
                if (previous && previous !== transaction.status) showCardResult(transaction, page.balanceVnd);
            }
            pendingCards = new Map(page.transactions.filter(isCardPending).map(item => [item.reference, item.status]));
        } catch (error) {
            if (version === loadVersion && location.hash === route) status.textContent = error.message;
        }
    }

    function isCardPending(transaction) {
        return transaction.method === 'CARD' && ['PENDING', 'MAINTENANCE'].includes(transaction.status);
    }

    function showCardDialog(title, message) {
        if (location.hash !== route) return;
        get('scratch-card-result-title').textContent = title;
        get('scratch-card-result-message').textContent = message;
        if (!cardResult.open) cardResult.showModal();
    }

    function showCardResult(transaction, balance) {
        if (transaction.status === 'CREDITED') {
            if (cardResult.open) cardResult.close();
            setBalance(balance);
            showSuccess(transaction, balance, cardStatus);
        } else {
            const [title, message] = cardMessages[transaction.status];
            cardStatus.textContent = title + ' · ' + transaction.reference;
            showCardDialog(title, message);
        }
    }

    async function postTopUp(method, body) {
        const csrfResponse = await fetch('/api/auth/csrf', {cache: 'no-store'});
        if (!csrfResponse.ok) throw new Error('Chưa kết nối được với hệ thống nạp tiền.');
        const csrf = await csrfResponse.json();
        const response = await fetch('/api/topups/' + method, {
            method: 'POST',
            headers: {'Content-Type': 'application/json', [csrf.headerName]: csrf.token},
            body: JSON.stringify(body)
        });
        const result = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(result.detail || 'Chưa xử lý được giao dịch. Vui lòng thử lại.');
        return result;
    }

    async function update(action, message = actionStatus) {
        if (updating) return;
        updating = true;
        ++loadVersion;
        create.disabled = newTopUp.disabled = cardSubmit.disabled = true;
        message.textContent = '';
        try {
            await action();
            if (location.hash === route) await load();
        } catch (error) {
            message.textContent = error.message;
            if (message === cardStatus) showCardDialog('Chưa gửi được thẻ', error.message);
        } finally {
            updating = false;
            create.disabled = newTopUp.disabled = cardSubmit.disabled = false;
        }
    }

    form.addEventListener('submit', event => {
        event.preventDefault();
        update(async () => {
            requestKey ||= crypto.randomUUID();
            const transaction = await postTopUp('qr', {idempotencyKey: requestKey, amountVnd: amount.valueAsNumber});
            requestKey = undefined;
            editingAmount = false;
            selectPending(transaction);
            actionStatus.textContent = 'Đang chờ xác nhận từ SePay.';
            pending.focus();
        });
    });
    cardForm.addEventListener('input', () => { cardKey = undefined; });
    cardForm.addEventListener('submit', event => {
        event.preventDefault();
        update(async () => {
            cardKey ||= crypto.randomUUID();
            const transaction = await postTopUp('scratch-card', {
                idempotencyKey: cardKey,
                carrier: get('scratch-card-carrier').value,
                amountVnd: Number(get('scratch-card-amount').value),
                serial: get('scratch-card-serial').value,
                pin: get('scratch-card-pin').value
            });
            cardKey = undefined;
            cardForm.reset();
            if (isCardPending(transaction)) pendingCards.set(transaction.reference, transaction.status);
            showCardResult(transaction, transaction.balanceAfterVnd);
        }, cardStatus);
    });
    newTopUp.addEventListener('click', () => {
        editingAmount = true;
        selectPending(selected);
        actionStatus.textContent = '';
        amount.focus();
    });
    amount.addEventListener('input', () => { requestKey = undefined; });
    document.querySelectorAll('[data-topup-amount]').forEach(button => button.addEventListener('click', () => {
        amount.value = button.dataset.topupAmount;
        requestKey = undefined;
    }));
    get('topup').addEventListener('click', () => { location.hash = route; });
    login.addEventListener('click', () => document.querySelector('#authBox [data-auth="in"]').click());
    window.addEventListener('hashchange', () => { if (location.hash === route) load(); });
    window.addEventListener('account:changed', () => { if (location.hash === route) load(); });
    window.setInterval(() => {
        if (location.hash === route && (selected?.method === 'QR' || pendingCards.size) && !updating && !document.hidden) load();
    }, 5000);
    if (location.hash === route) load();
})();
