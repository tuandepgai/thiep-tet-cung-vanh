(() => {
    const dialog = document.querySelector('#auth');
    const form = document.querySelector('#auth-form');
    const displayName = document.querySelector('#auth-display');
    const username = document.querySelector('#auth-username');
    const password = document.querySelector('#auth-password');
    const confirmation = document.querySelector('#auth-confirm');
    const error = document.querySelector('#auth-error');
    const submit = document.querySelector('#auth-submit');
    const tabs = dialog.querySelectorAll('[data-auth-mode]');
    const userChip = document.querySelector('#auth-user');
    const guestButtons = document.querySelectorAll('#authBox [data-auth]');
    const logout = document.querySelector('#auth-logout');
    let mode = 'in';
    let toastTimer;
    let accountCheck;

    function renderAccount(account) {
        userChip.hidden = !account;
        guestButtons.forEach(button => { button.hidden = Boolean(account); });
        userChip.querySelector('.auth-name').textContent = account?.displayName || '';
        userChip.querySelector('.av').textContent = account ? Array.from(account.displayName)[0].toUpperCase() : '';
        userChip.title = account?.displayName || '';
        window.dispatchEvent(new CustomEvent('account:changed', {detail: Boolean(account)}));
    }

    function toast(message) {
        const status = document.querySelector('#auth-toast');
        status.textContent = message;
        status.style.display = 'block';
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => { status.style.display = 'none'; }, 3000);
    }

    function setMode(nextMode) {
        mode = nextMode;
        const registering = mode === 'up';
        document.querySelector('#auth-display-field').hidden = !registering;
        document.querySelector('#auth-confirm-field').hidden = !registering;
        displayName.required = registering;
        confirmation.required = registering;
        password.autocomplete = registering ? 'new-password' : 'current-password';
        password.minLength = registering ? 8 : 1;
        submit.textContent = registering ? 'Đăng ký' : 'Đăng nhập';
        tabs.forEach(tab => tab.setAttribute('aria-pressed', String(tab.dataset.authMode === mode)));
        password.value = '';
        confirmation.value = '';
        error.textContent = '';
    }

    async function post(action, payload) {
        const csrfResponse = await fetch('/api/auth/csrf', {cache: 'no-store'});
        if (csrfResponse.status === 404) throw new Error('Tài khoản chưa khả dụng ở chế độ xem trước.');
        if (!csrfResponse.ok) throw new Error('Chưa kết nối được với hệ thống tài khoản.');
        const csrf = await csrfResponse.json();
        const response = await fetch('/api/auth/' + action, {
            method: 'POST',
            headers: {'Content-Type': 'application/json', [csrf.headerName]: csrf.token},
            body: payload && JSON.stringify(payload)
        });
        if (response.status === 204) return null;
        if (response.status === 401 && action === 'refresh') return null;
        if (response.status === 403) throw new Error('Phiên đã thay đổi. Vui lòng thử lại.');
        const body = await response.json();
        if (!response.ok) {
            throw new Error(response.status < 500 && body.detail ? body.detail : 'Hệ thống tài khoản đang bận.');
        }
        return body;
    }

    function checkAccount() {
        if (submit.disabled || logout.disabled || accountCheck) return;
        accountCheck = (async () => {
            const response = await fetch('/api/auth/me', {cache: 'no-store'});
            if (!response.ok) return;
            const {account} = await response.json();
            if (account || response.headers.get('X-Refresh-Available') !== 'true') {
                renderAccount(account);
                return;
            }
            const refreshed = await post('refresh');
            if (refreshed) {
                renderAccount(refreshed);
                return;
            }
            // Một tab khác có thể đã đổi refresh token trong lúc yêu cầu này đang chạy.
            const current = await fetch('/api/auth/me', {cache: 'no-store'});
            if (current.ok) renderAccount((await current.json()).account);
        })().catch(() => {}).finally(() => { accountCheck = undefined; });
    }

    guestButtons.forEach(button => button.addEventListener('click', () => {
        form.reset();
        setMode(button.dataset.auth);
        dialog.showModal();
        (mode === 'up' ? displayName : username).focus();
    }));
    tabs.forEach(tab => tab.addEventListener('click', () => setMode(tab.dataset.authMode)));
    document.querySelector('#auth-close').addEventListener('click', () => dialog.close());
    dialog.addEventListener('close', () => form.reset());

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (submit.disabled) return;
        const registering = mode === 'up';
        if (registering && password.value !== confirmation.value) {
            error.textContent = 'Hai mật khẩu chưa khớp.';
            return;
        }
        if (new TextEncoder().encode(password.value).length > 72) {
            error.textContent = 'Mật khẩu được phép tối đa 72 byte.';
            return;
        }
        const input = {username: username.value.trim(), password: password.value};
        if (registering) input.displayName = displayName.value.trim();
        submit.disabled = true;
        tabs.forEach(tab => { tab.disabled = true; });
        error.textContent = '';
        try {
            await accountCheck;
            const account = await post(registering ? 'register' : 'login', input);
            renderAccount(account);
            dialog.close();
            toast(registering ? 'Tạo tài khoản thành công' : 'Đăng nhập thành công');
        } catch (failure) {
            error.textContent = failure instanceof TypeError ? 'Không kết nối được với máy chủ.' : failure.message;
        } finally {
            submit.disabled = false;
            tabs.forEach(tab => { tab.disabled = false; });
        }
    });

    logout.addEventListener('click', async () => {
        logout.disabled = true;
        try {
            await accountCheck;
            await post('logout');
            renderAccount(null);
            toast('Đã đăng xuất');
        } catch {
            toast('Chưa đăng xuất được. Vui lòng thử lại.');
        } finally {
            logout.disabled = false;
        }
    });

    document.addEventListener('visibilitychange', () => {
        if (!document.hidden) checkAccount();
    });
    checkAccount();
})();
