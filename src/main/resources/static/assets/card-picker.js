(() => {
    const page = document.querySelector('#card-picker');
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
    const homeTitle = document.title;
    const pickerRoute = '#chon-thiep';
    const currency = new Intl.NumberFormat('vi-VN');
    let catalog;
    let loading = false;
    let activePackage;
    let pickedScene;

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

    function openPreview(scene) {
        const starCount = stars(scene.rare ? activePackage.maxStars : activePackage.minStars);
        const image = preview.querySelector('img');
        preview.querySelector('h3').textContent = scene.title;
        preview.querySelector('.note').textContent = category(scene) + ' · ' + starCount + ' · gói ' + price(activePackage);
        preview.querySelector('.pvn').textContent = activePackage.randomDraw
            ? 'Gói ' + price(activePackage) + ' quay ngẫu nhiên một cảnh bạn chưa có.'
            : 'Gói ' + price(activePackage) + ' cho bạn tự chọn đúng cảnh này.';
        image.hidden = false;
        image.onerror = () => { image.hidden = true; };
        image.src = imageUrl(scene, activePackage);
        image.alt = scene.title;
        previewSelect.hidden = activePackage.randomDraw;
        preview.showModal();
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
                openPreview(scene);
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

    async function loadCatalog() {
        if (loading) return;
        loading = true;
        retry.hidden = true;
        status.textContent = 'Đang tải gói thiệp và cảnh…';
        try {
            const response = await fetch('/api/catalog');
            if (!response.ok) throw new Error('HTTP ' + response.status);
            catalog = await response.json();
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
            status.textContent = 'Chưa tải được danh sách gói và cảnh.';
            retry.hidden = false;
        } finally {
            loading = false;
        }
    }

    function route() {
        const isPicker = location.hash.split('?')[0] === pickerRoute;
        const changed = page.hidden === isPicker;
        home.hidden = isPicker;
        page.hidden = !isPicker;
        document.body.classList.toggle('canh', isPicker);
        document.title = isPicker ? 'Chọn thiệp | Thiệp Tết Idol' : homeTitle;
        document.querySelectorAll('[data-v="home"], [data-v="canh"]').forEach(link => {
            const active = link.dataset.v === (isPicker ? 'canh' : 'home');
            link.classList.toggle('on', active);
            if (active) link.setAttribute('aria-current', 'page');
            else link.removeAttribute('aria-current');
        });
        if (changed) {
            if (isPicker) window.scrollTo(0, 0);
            else document.getElementById(location.hash.slice(1))?.scrollIntoView();
        }
        if (isPicker) {
            if (document.querySelector('#pop').open) document.querySelector('#pop').close();
            if (catalog) restoreSelection();
            else loadCatalog();
        } else if (preview.open) {
            preview.close();
        }
    }

    function checkout(action) {
        if (!activePackage || (!activePackage.randomDraw && !pickedScene)) return;
        if (preview.open) preview.close();
        window.dispatchEvent(new CustomEvent('checkout:selection', {detail: {
            action,
            item: {
                packageCode: activePackage.code,
                sceneCode: activePackage.randomDraw ? null : pickedScene.code,
                title: activePackage.randomDraw ? activePackage.label : pickedScene.title
            }
        }}));
    }
    document.querySelector('#picker-add').addEventListener('click', () => checkout('add'));
    document.querySelector('#picker-buy').addEventListener('click', () => checkout('buy'));
    previewSelect.addEventListener('click', () => preview.close());
    preview.querySelectorAll('[data-checkout-action]').forEach(button => {
        button.addEventListener('click', () => checkout(button.dataset.checkoutAction));
    });
    retry.addEventListener('click', loadCatalog);
    window.addEventListener('hashchange', route);
    route();
})();
