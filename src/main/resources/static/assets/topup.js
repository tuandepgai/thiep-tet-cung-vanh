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
    const confirm = get('topup-confirm');
    const newTopUp = get('topup-new');
    const qrImage = get('topup-qr-image');
    const success = get('topup-success');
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
    let loadVersion = 0;
    let localEnabled = false;
    let qrEnabled = false;
    let updating = false;
    let editingAmount = false;
    let renderedHistory;

    function setBalance(balance) {
        const formatted = money(balance);
        get('topup-balance').textContent = formatted;
        get('bal').textContent = formatted;
    }

    function showSuccess(transaction, balance) {
        actionStatus.textContent = 'Giao dịch đã cộng ' + money(transaction.amountVnd) + ' vào số dư.';
        if (location.hash !== route || success.open) return;
        get('topup-success-amount').textContent = money(transaction.amountVnd);
        get('topup-success-balance').textContent = money(balance);
        success.showModal();
    }

    function canResume(transaction) {
        return transaction?.status === 'PENDING' && (transaction.method === 'QR'
            ? qrEnabled && Boolean(transaction.qr) : localEnabled);
    }

    function selectPending(transaction) {
        selected = canResume(transaction) ? transaction : null;
        pending.hidden = !selected || editingAmount;
        form.hidden = (!qrEnabled && !localEnabled) || !pending.hidden;
        const qr = selected?.qr;
        qrImage.hidden = !qr;
        get('topup-qr').hidden = !qr;
        get('topup-qr-owner').hidden = !qr;
        confirm.hidden = !selected || selected.method !== 'LOCAL';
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
        const history = JSON.stringify([localEnabled, qrEnabled, transactions]);
        if (history === renderedHistory) return;
        renderedHistory = history;
        const rows = transactions.map(transaction => {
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
            const credited = transaction.status === 'CREDITED';
            methodCell.textContent = isQr ? 'Chuyển khoản QR' : 'Nạp thử';
            const details = document.createElement('small');
            details.textContent = credited ? transaction.reference
                : (isQr ? 'Chờ chuyển khoản' : 'Chờ xác nhận thử') + ' · ' + transaction.reference;
            methodCell.append(details);
            if (canResume(transaction)) {
                const button = document.createElement('button');
                button.type = 'button';
                button.className = 'topup-resume';
                button.textContent = 'Tiếp tục';
                button.addEventListener('click', () => {
                    editingAmount = false;
                    selectPending(transaction);
                    actionStatus.textContent = '';
                    pending.focus();
                });
                methodCell.append(button);
            }
            const amountCell = document.createElement('td');
            amountCell.textContent = (credited ? '+' : '') + money(transaction.amountVnd);
            row.append(dateCell, methodCell, amountCell);
            return row;
        });
        get('topup-rows').replaceChildren(...rows);
        get('topup-table').hidden = !rows.length;
        get('topup-empty').hidden = Boolean(rows.length);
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
                status.textContent = 'Bạn cần đăng nhập để xem số dư và nạp tiền.';
                login.hidden = false;
                return;
            }
            if (!response.ok) throw new Error('Chưa tải được dữ liệu nạp tiền.');
            const page = await response.json();
            if (version !== loadVersion || location.hash !== route) return;
            localEnabled = page.localTopUpEnabled;
            qrEnabled = page.qrEnabled;
            content.hidden = false;
            create.textContent = qrEnabled ? 'Tạo mã QR' : 'Tạo giao dịch nạp thử';
            get('topup-method-status').textContent = qrEnabled
                ? page.qrDemo ? 'Chế độ test. Mô phỏng giao dịch bằng SePay CLI, không chuyển khoản thật.'
                    : 'Quét mã để điền sẵn số tiền và nội dung chuyển khoản. Ví tự cập nhật khi SePay xác nhận.'
                : localEnabled ? 'Nạp thử cục bộ.' : 'Chuyển khoản QR chưa khả dụng.';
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
        } catch (error) {
            if (version === loadVersion && location.hash === route) status.textContent = error.message;
        }
    }

    async function post(path, body) {
        const csrfResponse = await fetch('/api/auth/csrf', {cache: 'no-store'});
        if (!csrfResponse.ok) throw new Error('Chưa kết nối được với hệ thống nạp tiền.');
        const csrf = await csrfResponse.json();
        const response = await fetch('/api/topups' + path, {
            method: 'POST',
            headers: {'Content-Type': 'application/json', [csrf.headerName]: csrf.token},
            body: body ? JSON.stringify(body) : undefined
        });
        const result = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(result.detail || 'Chưa xử lý được giao dịch. Vui lòng thử lại.');
        return result;
    }

    async function update(action) {
        if (updating) return;
        updating = true;
        ++loadVersion;
        create.disabled = confirm.disabled = newTopUp.disabled = true;
        actionStatus.textContent = '';
        try {
            await action();
            if (location.hash === route) await load();
        } catch (error) {
            actionStatus.textContent = error.message;
        } finally {
            updating = false;
            create.disabled = confirm.disabled = newTopUp.disabled = false;
        }
    }

    form.addEventListener('submit', event => {
        event.preventDefault();
        update(async () => {
            requestKey ||= crypto.randomUUID();
            const transaction = await post(qrEnabled ? '/qr' : '/local',
                {idempotencyKey: requestKey, amountVnd: amount.valueAsNumber});
            requestKey = undefined;
            editingAmount = false;
            selectPending(transaction);
            actionStatus.textContent = transaction.method === 'QR' ? 'Đang chờ xác nhận từ SePay.'
                : 'Đã tạo giao dịch. Xác nhận để cộng số dư thử.';
            pending.focus();
        });
    });
    confirm.addEventListener('click', () => {
        if (selected?.method !== 'LOCAL') return;
        const reference = selected.reference;
        update(async () => {
            const transaction = await post('/local/' + encodeURIComponent(reference) + '/confirm');
            editingAmount = true;
            selectPending(null);
            setBalance(transaction.balanceAfterVnd);
            showSuccess(transaction, transaction.balanceAfterVnd);
        });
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
        if (location.hash === route && selected?.method === 'QR' && !updating && !document.hidden) load();
    }, 5000);
    if (location.hash === route) load();
})();
