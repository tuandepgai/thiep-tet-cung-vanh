(() => {
    const page = document.querySelector('#card-picker');
    const topup = document.querySelector('#topup-page');
    const home = document.querySelector('#v-home');
    const tiers = document.querySelector('#picker-tiers');
    const grid = document.querySelector('#picker-grid');
    const status = document.querySelector('#picker-status');
    const retry = document.querySelector('#picker-retry');
    const odds = document.querySelector('#picker-odds');
    const buybar = document.querySelector('#picker-buybar');
    const selection = document.querySelector('#picker-selection');
    const preview = document.querySelector('#scene-preview');
    const previewSelect = document.querySelector('#picker-preview-select');
    const previewActions = preview.querySelector('.pvb');
    const previewCard = preview.querySelector('.reveal .card');
    const previewImage = previewCard.querySelector('img');
    const homeTitle = document.title;
    const pickerRoute = '#chon-thiep';
    const currency = new Intl.NumberFormat('vi-VN');
    let catalog;
    let catalogRequest;
    let loading = false;
    let activePackage;
    let pickedScene;
    let previewAnimation;
    let previewItem;

    const price = item => currency.format(item.priceVnd) + 'đ';
    const stars = count => '★'.repeat(count);
    const isGame = scene => scene.category === 'gaming';
    const category = scene => isGame(scene) ? 'Cảnh game thủ' : 'Cảnh đời thường';
    const imageUrl = (scene, item) => '/assets/the/vanh-' + encodeURIComponent(scene.code.toLowerCase()) + '-' + item.code + '.jpg';

    function updateSelection() {
        let message = 'Bấm vào 1 cảnh để chọn · gói ' + price(activePackage);
        if (activePackage.randomDraw) {
            message = 'Gói ' + price(activePackage) + ' · ' + activePackage.label + ' · quay ra 1 cảnh bạn chưa có';
        } else if (pickedScene) {
            message = 'Đã chọn ' + pickedScene.title + ' · ' + price(activePackage);
        }
        selection.textContent = message;
        const disabled = !catalog.scenes.length || (!activePackage.randomDraw && !pickedScene);
        document.querySelector('#picker-add').disabled = disabled;
        document.querySelector('#picker-buy').disabled = disabled;
    }

    function rememberSelection() {
        const params = new URLSearchParams({goi: activePackage.code});
        if (pickedScene) params.set('canh', pickedScene.code);
        history.replaceState(history.state, '', pickerRoute + '?' + params);
    }

    function showSelection(tile, selected) {
        tile.classList.toggle('sel', selected);
        const button = tile.querySelector('.scene-select');
        button.setAttribute('aria-pressed', String(selected));
        button.textContent = selected ? 'Đã chọn' : 'Chọn cảnh';
    }

    function selectScene(scene, tile) {
        const previous = grid.querySelector('.sel');
        if (previous && previous !== tile) showSelection(previous, false);
        pickedScene = scene;
        showSelection(tile, true);
        rememberSelection();
        updateSelection();
    }

    function animatePreviewFromCenter() {
        previewAnimation?.cancel();
        if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;

        const dialog = preview.getBoundingClientRect();
        const card = previewCard.getBoundingClientRect();
        const offsetX = dialog.left + dialog.width / 2 - (card.left + card.width / 2);
        const offsetY = dialog.top + dialog.height / 2 - (card.top + card.height / 2);
        previewAnimation = previewCard.animate([
            {transform: `translate(${offsetX}px, ${offsetY}px) scale(.28)`, opacity: .35},
            {transform: 'none', opacity: 1}
        ], {duration: 550, easing: 'cubic-bezier(.18, .72, .28, 1)'});
    }

    function openPreview(cardPackage, scene, product) {
        const title = scene?.title || product.title;
        const starCount = stars(scene?.rare ? cardPackage.maxStars : cardPackage.minStars);
        preview.querySelector('h3').textContent = title;
        preview.querySelector('.note').textContent = (scene ? category(scene) : cardPackage.label)
            + ' · ' + starCount + ' · gói ' + price(cardPackage);
        preview.querySelector('.pvn').textContent = cardPackage.randomDraw
            ? 'Gói ' + price(cardPackage) + ' quay ngẫu nhiên một cảnh bạn chưa có.'
            : scene ? 'Gói ' + price(cardPackage) + ' cho bạn tự chọn đúng cảnh này. ' + cardPackage.label + '.'
                : cardPackage.description;
        previewImage.hidden = false;
        previewImage.onerror = () => { previewImage.hidden = true; };
        previewImage.src = scene ? imageUrl(scene, cardPackage) : product.image;
        previewImage.alt = title;
        previewItem = cardPackage.randomDraw || scene ? {
            packageCode: cardPackage.code,
            sceneCode: cardPackage.randomDraw ? null : scene.code,
            title: cardPackage.randomDraw ? cardPackage.label : title
        } : null;
        previewActions.hidden = !previewItem;
        previewSelect.hidden = Boolean(previewItem);
        if (!previewItem) previewSelect.href = product.pickerHref;
        preview.showModal();
        animatePreviewFromCenter();
    }

    function renderScenes() {
        const template = document.querySelector('#picker-scene-template');
        const tiles = catalog.scenes.map(scene => {
            const tile = template.content.firstElementChild.cloneNode(true);
            const image = tile.querySelector('img');
            const label = tile.querySelector('.tag');
            const previewButton = tile.querySelector('.scene-preview-button');
            const selectButton = tile.querySelector('.scene-select');
            const rare = scene.rare && activePackage.minStars !== activePackage.maxStars;
            image.addEventListener('error', () => {
                image.hidden = true;
                tile.querySelector('.scene-fallback').hidden = false;
            }, {once: true});
            image.src = imageUrl(scene, activePackage);
            showSelection(tile, pickedScene?.code === scene.code);
            previewButton.setAttribute('aria-label', 'Xem trước ' + scene.title);
            selectButton.setAttribute('aria-label', 'Chọn cảnh ' + scene.title);
            selectButton.hidden = activePackage.randomDraw;
            label.textContent = category(scene);
            label.classList.add(isGame(scene) ? 'ff' : 'dt');
            tile.querySelector('.n').textContent = scene.title;
            tile.querySelector('.st').textContent = stars(scene.rare ? activePackage.maxStars : activePackage.minStars)
                + (rare ? ' · hiếm' : '');
            selectButton.addEventListener('click', () => selectScene(scene, tile));
            previewButton.addEventListener('click', () => {
                if (!activePackage.randomDraw) selectScene(scene, tile);
                openPreview(activePackage, scene);
            });
            return tile;
        });
        grid.replaceChildren(...tiles);
    }

    function renderOdds() {
        odds.hidden = !activePackage.randomDraw || !catalog.scenes.length;
        if (odds.hidden) return;
        const everyday = catalog.scenes.some(scene => !isGame(scene));
        const gaming = catalog.scenes.some(isGame);
        const everydayPercent = everyday ? (gaming ? catalog.everydayPercent : 100) : 0;
        const gamingPercent = 100 - everydayPercent;
        const segments = odds.querySelectorAll('.bar i');
        segments[0].style.width = everydayPercent + '%';
        segments[1].style.width = gamingPercent + '%';
        odds.querySelector('.t').textContent = 'Đời thường ' + everydayPercent + '% · Game thủ '
            + gamingPercent + '% · ' + catalog.scenes.length + ' cảnh';
    }

    function renderPackage() {
        tiers.querySelectorAll('button').forEach(button => {
            const active = Number(button.dataset.code) === activePackage.code;
            button.classList.toggle('on', active);
            button.setAttribute('aria-pressed', String(active));
        });
        renderOdds();
        renderScenes();
        updateSelection();
    }

    function restoreSelection() {
        const params = new URLSearchParams(location.hash.split('?')[1]);
        activePackage = catalog.packages.find(item => String(item.code) === params.get('goi')) || catalog.packages[0];
        if (!activePackage) return;
        pickedScene = activePackage.randomDraw ? undefined : catalog.scenes.find(scene => scene.code === params.get('canh'));
        renderPackage();
    }

    function fetchCatalog() {
        catalogRequest ||= fetch('/api/catalog').then(response => {
            if (!response.ok) throw new Error('HTTP ' + response.status);
            return response.json();
        }).catch(error => {
            catalogRequest = undefined;
            throw error;
        });
        return catalogRequest;
    }

    async function openHomePreview({detail: product}) {
        const hash = location.hash;
        const selection = new URLSearchParams(product.pickerHref.split('?')[1]);
        try {
            const available = await fetchCatalog();
            if (location.hash !== hash) return;
            const cardPackage = available.packages.find(item => String(item.code) === selection.get('goi'));
            const scene = available.scenes.find(item => item.code === selection.get('canh'));
            if (cardPackage && (!selection.has('canh') || scene)) openPreview(cardPackage, scene, product);
            else product.showFallback();
        } catch {
            if (location.hash === hash) product.showFallback();
        }
    }

    async function loadCatalog() {
        if (loading) return;
        loading = true;
        retry.hidden = true;
        status.textContent = 'Đang tải gói thiệp và cảnh…';
        try {
            catalog = await fetchCatalog();
            const template = document.querySelector('#picker-tier-template');
            const buttons = catalog.packages.map(item => {
                const button = template.content.firstElementChild.cloneNode(true);
                const descriptions = button.querySelectorAll('small span');
                button.dataset.code = item.code;
                button.querySelector('.p').textContent = price(item);
                button.querySelector('.s').textContent = stars(item.minStars)
                    + (item.minStars === item.maxStars ? '' : '–' + stars(item.maxStars));
                descriptions[0].textContent = item.label;
                descriptions[1].textContent = item.description;
                button.addEventListener('click', () => {
                    if (activePackage === item) return;
                    activePackage = item;
                    pickedScene = undefined;
                    rememberSelection();
                    renderPackage();
                });
                return button;
            });
            tiers.replaceChildren(...buttons);
            status.textContent = !buttons.length ? 'Hiện chưa có gói thiệp.'
                : !catalog.scenes.length ? 'Hiện chưa có cảnh thiệp.' : '';
            buybar.hidden = !buttons.length;
            restoreSelection();
        } catch {
            catalog = undefined;
            catalogRequest = undefined;
            status.textContent = 'Chưa tải được danh sách gói và cảnh.';
            retry.hidden = false;
        } finally {
            loading = false;
        }
    }

    function route() {
        const hash = location.hash.split('?')[0];
        const isPicker = hash === pickerRoute;
        const isTopup = hash === '#nap-tien';
        const changed = page.hidden === isPicker || topup.hidden === isTopup;
        home.hidden = isPicker || isTopup;
        page.hidden = !isPicker;
        topup.hidden = !isTopup;
        document.body.classList.toggle('canh', isPicker);
        document.title = isPicker ? 'Chọn thiệp | Thiệp Tết Idol' : isTopup ? 'Nạp tiền | Thiệp Tết Idol' : homeTitle;
        document.querySelectorAll('[data-v="home"], [data-v="canh"], [data-v="nap"]').forEach(link => {
            const active = link.dataset.v === (isPicker ? 'canh' : isTopup ? 'nap' : 'home');
            link.classList.toggle('on', active);
            if (active) link.setAttribute('aria-current', 'page');
            else link.removeAttribute('aria-current');
        });
        if (changed) {
            if (isPicker || isTopup) window.scrollTo(0, 0);
            else document.getElementById(location.hash.slice(1))?.scrollIntoView();
        }
        const popup = document.querySelector('#pop');
        if ((isPicker || isTopup) && popup.open) popup.close();
        if (isPicker) {
            if (catalog) restoreSelection();
            else loadCatalog();
        } else if (preview.open) {
            preview.close();
        }
    }

    function checkout(action, item) {
        if (preview.open) preview.close();
        window.dispatchEvent(new CustomEvent('checkout:selection', {detail: {action, item}}));
    }

    function checkoutSelection(action) {
        if (!activePackage || (!activePackage.randomDraw && !pickedScene)) return;
        checkout(action, {
            packageCode: activePackage.code,
            sceneCode: activePackage.randomDraw ? null : pickedScene.code,
            title: activePackage.randomDraw ? activePackage.label : pickedScene.title
        });
    }

    document.querySelector('#picker-add').addEventListener('click', () => checkoutSelection('add'));
    document.querySelector('#picker-buy').addEventListener('click', () => checkoutSelection('buy'));
    preview.addEventListener('close', () => previewAnimation?.cancel());
    previewSelect.addEventListener('click', () => preview.close());
    previewActions.querySelectorAll('[data-checkout-action]').forEach(button => {
        button.addEventListener('click', () => {
            if (previewItem) checkout(button.dataset.checkoutAction, previewItem);
        });
    });
    retry.addEventListener('click', loadCatalog);
    window.addEventListener('card-preview:home', openHomePreview);
    window.addEventListener('hashchange', route);
    route();
})();
