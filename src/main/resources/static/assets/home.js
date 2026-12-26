const themeToggle = document.querySelector('#thm');
const root = document.documentElement;

function getPreference(key) {
    try {
        return localStorage.getItem(key);
    } catch {
        return null;
    }
}

function savePreference(key, value) {
    try {
        localStorage.setItem(key, value);
    } catch {
        // The page still works when browser storage is unavailable.
    }
}

function setDarkTheme(dark) {
    root.classList.toggle('dark', dark);
    themeToggle.setAttribute('aria-pressed', String(dark));
}

setDarkTheme(getPreference('thiep-theme') === 'dark');
themeToggle.addEventListener('click', () => {
    const dark = !root.classList.contains('dark');
    setDarkTheme(dark);
    savePreference('thiep-theme', dark ? 'dark' : 'light');
});

const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');

function setupCarousel(track) {
    if (track.children.length < 2) return;
    const carousel = track.closest('.car');
    const slides = Array.from(track.children);
    const dots = Array.from(document.querySelectorAll('#cdots button'));
    let currentSlide = 0;
    let interval;
    let touchStart;

    function showSlide(index) {
        currentSlide = (index + slides.length) % slides.length;
        track.style.transform = 'translateX(-' + currentSlide * 100 + '%)';
        slides.forEach((slide, position) => {
            const active = position === currentSlide;
            slide.tabIndex = active ? 0 : -1;
            slide.setAttribute('aria-hidden', String(!active));
            dots[position].classList.toggle('on', active);
            dots[position].setAttribute('aria-pressed', String(active));
        });
    }

    function scheduleRotation() {
        clearInterval(interval);
        if (!reducedMotion.matches && !document.hidden && !carousel.matches(':focus-within, :hover')) {
            interval = setInterval(() => showSlide(currentSlide + 1), 5000);
        }
    }

    document.querySelector('#cpv').addEventListener('click', () => showSlide(currentSlide - 1));
    document.querySelector('#cnx').addEventListener('click', () => showSlide(currentSlide + 1));
    dots.forEach((dot, index) => dot.addEventListener('click', () => showSlide(index)));
    carousel.addEventListener('mouseenter', scheduleRotation);
    carousel.addEventListener('mouseleave', scheduleRotation);
    carousel.addEventListener('focusin', scheduleRotation);
    carousel.addEventListener('focusout', () => requestAnimationFrame(scheduleRotation));
    document.addEventListener('visibilitychange', scheduleRotation);
    reducedMotion.addEventListener('change', scheduleRotation);
    track.addEventListener('touchstart', event => {
        touchStart = event.touches[0].clientX;
    }, {passive: true});
    track.addEventListener('touchend', event => {
        if (touchStart === undefined) return;
        const distance = event.changedTouches[0].clientX - touchStart;
        if (Math.abs(distance) > 40) showSlide(currentSlide + (distance < 0 ? 1 : -1));
        touchStart = undefined;
    });
    track.addEventListener('touchcancel', () => { touchStart = undefined; });
    scheduleRotation();
}

function setupPopup(popup) {
    const popupPreference = 'thiep-pop-off';
    document.querySelector('#popc').addEventListener('click', () => popup.close());
    document.querySelector('#poph').addEventListener('click', () => {
        savePreference(popupPreference, String(Date.now() + 3_600_000));
        popup.close();
    });
    popup.addEventListener('click', event => {
        if (event.target === popup || event.target.closest('a')) popup.close();
    });
    if (!location.hash.startsWith('#chon-thiep') && location.hash !== '#nap-tien'
            && Date.now() >= Number(getPreference(popupPreference))) {
        popup.showModal();
    }
}

function setupProductTrack(row) {
    const items = row.querySelector('.ptrack');
    function move(direction) {
        items.scrollBy({left: direction * items.clientWidth * 0.8, behavior: reducedMotion.matches ? 'instant' : 'smooth'});
    }
    row.querySelector('.l').addEventListener('click', () => move(-1));
    row.querySelector('.r').addEventListener('click', () => move(1));
}

const more = document.querySelector('#seoB');
more.setAttribute('aria-expanded', 'false');
more.addEventListener('click', () => {
    const expanded = document.querySelector('#seo').classList.toggle('open');
    more.setAttribute('aria-expanded', String(expanded));
    more.querySelector('span').textContent = expanded ? 'Thu gọn nội dung' : 'Xem thêm nội dung';
});

document.querySelector('#totop').addEventListener('click', event => {
    event.preventDefault();
    window.scrollTo({top: 0, behavior: reducedMotion.matches ? 'instant' : 'smooth'});
});

const notice = document.querySelector('#notice');
const noticeChoose = document.querySelector('#notice-choose');
noticeChoose.addEventListener('click', () => notice.close());

function showNotice(title, details, image, pickerHref) {
    document.querySelector('#notice-title').textContent = title;
    document.querySelector('#notice-description').textContent = details;
    const preview = document.querySelector('#notice-image');
    if (image) {
        preview.src = image;
        preview.alt = title;
    } else {
        preview.removeAttribute('src');
    }
    preview.hidden = !image;
    noticeChoose.hidden = !pickerHref;
    if (pickerHref) noticeChoose.href = pickerHref;
    notice.showModal();
}

document.addEventListener('click', event => {
    const control = event.target.closest('a, button');
    if (!control) return;
    const feature = control.dataset.feature;
    const image = control.dataset.preview;
    const href = control.getAttribute('href');
    const hashTarget = href?.split('?')[0];
    const unknownAnchor = hashTarget?.startsWith('#') && hashTarget.length > 1
        && !['#chon-thiep', '#nap-tien'].includes(hashTarget) && !document.getElementById(hashTarget.slice(1));
    if (image || feature || control.matches('#chBtn, [data-soon]')
            || unknownAnchor) {
        event.preventDefault();
        const title = feature || control.title || control.getAttribute('aria-label') || control.textContent.trim();
        if (image && control.dataset.pickerHref) {
            window.dispatchEvent(new CustomEvent('card-preview:home', {detail: {
                title, image, pickerHref: control.dataset.pickerHref,
                showFallback: () => showNotice(title, 'Bạn đang xem ảnh thiệp mẫu.', image, control.dataset.pickerHref)
            }}));
            return;
        }
        showNotice(title, image ? 'Bạn đang xem ảnh thiệp mẫu.' : 'Tính năng này chưa mở.', image, control.dataset.pickerHref);
    }
});

const search = document.querySelector('#q');
const results = document.querySelector('#sres');
results.removeAttribute('role');
results.setAttribute('aria-live', 'polite');
const policies = [
    {title: 'Hướng dẫn mua thiệp', href: '#cs-huong-dan'},
    {title: 'Chính sách bảo mật ảnh', href: '#cs-bao-mat'},
    {title: 'Liên hệ', href: '#cs-lien-he'}
];
function searchKey(value) {
    return value.toLowerCase().normalize('NFD').replace(/\p{M}/gu, '').replaceAll('đ', 'd').trim();
}

function showResults() {
    const query = searchKey(search.value);
    results.replaceChildren();
    results.classList.toggle('on', Boolean(query));
    if (!query) return;

    const entries = Array.from(document.querySelectorAll('#shopRows .product-preview[data-preview]'), preview => ({
        title: preview.dataset.feature,
        keywords: preview.closest('.pitem').querySelector('.pp').textContent.replace('.000đ', 'k'),
        href: preview.dataset.pickerHref,
        image: preview.dataset.preview
    })).concat(policies);
    const matches = entries.filter(entry => searchKey(entry.title + ' ' + (entry.keywords || '')).includes(query));
    for (const entry of matches.slice(0, 7)) {
        const link = document.createElement('a');
        link.href = entry.href;
        link.textContent = entry.title;
        if (entry.image) {
            link.dataset.feature = entry.title;
            link.dataset.preview = entry.image;
            link.dataset.pickerHref = entry.href;
        }
        link.addEventListener('click', () => results.classList.remove('on'));
        results.append(link);
    }
    if (matches.length === 0) {
        const empty = document.createElement('p');
        empty.textContent = 'Không tìm thấy kết quả.';
        results.append(empty);
    }
}

search.addEventListener('input', showResults);
search.addEventListener('focus', showResults);
search.addEventListener('keydown', event => {
    if (event.key === 'Escape') results.classList.remove('on');
    if (event.key === 'ArrowDown') results.querySelector('a')?.focus();
});
search.closest('.srch').addEventListener('focusout', event => {
    if (!event.currentTarget.contains(event.relatedTarget)) results.classList.remove('on');
});

function mediaLink(item, className) {
    const link = document.createElement('a');
    link.className = className;
    const href = item.link === '#canh' ? '#chon-thiep' : item.link === '#nap' ? '#nap-tien' : item.link;
    const target = new URL(href, location.origin);
    if (target.protocol === 'https:' || target.origin === location.origin && target.protocol === location.protocol) {
        link.href = href;
    }
    const image = document.createElement('img');
    image.src = item.image;
    image.alt = item.alt;
    image.width = 1600;
    image.height = 500;
    link.append(image);
    return link;
}

function renderBanners(banners) {
    const track = document.querySelector('#ctr');
    track.closest('.car').hidden = banners.length === 0;
    const dots = document.querySelector('#cdots');
    const controls = document.querySelectorAll('#cpv, #cnx, #cdots');
    controls.forEach(control => { control.hidden = banners.length < 2; });

    banners.forEach((banner, index) => {
        const slide = mediaLink(banner, 'sl');
        slide.tabIndex = index === 0 ? 0 : -1;
        slide.setAttribute('aria-hidden', String(index !== 0));
        track.append(slide);

        const dot = document.createElement('button');
        dot.type = 'button';
        dot.classList.toggle('on', index === 0);
        dot.setAttribute('aria-label', 'Banner ' + (index + 1));
        dot.setAttribute('aria-pressed', String(index === 0));
        dots.append(dot);
    });
    setupCarousel(track);
}

function productCard(item) {
    const card = document.querySelector('#product-template').content.firstElementChild.cloneNode(true);
    const badge = card.querySelector('.pbadge');
    const preview = card.querySelector('.product-preview');
    const action = card.querySelector('.product-action');
    card.querySelector('.pt').textContent = item.title;
    card.querySelector('.ps').textContent = item.description;
    card.querySelector('.pp').textContent = item.price;
    badge.textContent = item.badge;
    badge.hidden = !item.badge;

    if (item.imageUrl) {
        const selection = new URLSearchParams({goi: item.packageCode});
        if (item.sceneCode) selection.set('canh', item.sceneCode);
        action.href = '#chon-thiep?' + selection;
        preview.querySelector('img').src = item.imageUrl;
        preview.setAttribute('aria-label', 'Xem trước ' + item.title);
        preview.dataset.feature = item.title;
        preview.dataset.preview = item.imageUrl;
        preview.dataset.pickerHref = action.getAttribute('href');
    } else {
        preview.hidden = true;
        card.querySelector('.ptile').hidden = false;
        action.href = '#nap-tien';
        action.textContent = 'Nạp tiền ›';
    }
    return card;
}

function renderCatalog(catalog, shop) {
    const template = document.querySelector('#product-row-template');
    const rows = catalog.map(category => {
        const row = template.content.firstElementChild.cloneNode(true);
        row.querySelector('h2 span').textContent = category.title;
        row.querySelector('.ptrack').append(...category.items.map(productCard));
        setupProductTrack(row);
        return row;
    });
    shop.replaceChildren(...rows);
}

function renderHomeContent(content) {
    const title = document.querySelector('#heroT');
    const accent = content.title.endsWith(' Vanh');
    title.querySelector('span').textContent = accent ? content.title.slice(0, -4) : content.title;
    title.querySelector('em').textContent = accent ? 'Vanh' : '';
    document.querySelector('#heroP').textContent = content.description;
    document.querySelector('#ftA').textContent = content.footerAbout;
    document.querySelector('#ftW').textContent = content.footerPrivacy;
    const loadBar = document.querySelector('#loadbar');
    loadBar.textContent = content.busyMessage || '';
    loadBar.hidden = !content.busyMessage;

    renderBanners(content.banners);
    if (content.popupEnabled && content.popupItems.length) {
        document.querySelector('#popI').append(...content.popupItems.map(item => mediaLink(item, 'bn img')));
        setupPopup(document.querySelector('#pop'));
    }
}

async function loadHome() {
    const shop = document.querySelector('#shopRows');
    const status = document.createElement('p');
    status.setAttribute('role', 'status');
    status.textContent = 'Đang tải danh mục thiệp…';
    shop.replaceChildren(status);
    shop.setAttribute('aria-busy', 'true');

    try {
        const response = await fetch('/api/home');
        if (!response.ok) throw new Error('HTTP ' + response.status);
        const {content, catalog} = await response.json();
        renderCatalog(catalog, shop);
        renderHomeContent(content);
        if (document.activeElement === search) showResults();
    } catch {
        status.textContent = 'Chưa tải được dữ liệu trang chủ.';
        const retry = document.createElement('button');
        retry.type = 'button';
        retry.className = 'btn b2';
        retry.textContent = 'Thử lại';
        retry.addEventListener('click', loadHome, {once: true});
        shop.replaceChildren(status, retry);
    } finally {
        shop.setAttribute('aria-busy', 'false');
    }
}

function setupHomeActivity() {
    const ticker = document.querySelector('#tick');
    const leaderboard = document.querySelector('#home-leaderboard');
    const empty = document.querySelector('#home-leaderboard-empty');
    const model = document.querySelector('#home-model-progress');
    const gaming = document.querySelector('#home-gaming-progress');
    const progressScenes = document.querySelector('#home-progress-scenes');
    const emptyProgress = {goldScenes: [], holoScenes: [], sharedScenes: []};
    let purchases = [];
    let activityVersion = 0;

    function renderPurchases() {
        ticker.classList.toggle('is-moving', purchases.length > 0);
        if (!purchases.length) {
            ticker.textContent = 'Chưa có giao dịch';
            return;
        }
        const group = document.createElement('div');
        group.className = 'ticker-group';
        for (const purchase of purchases) {
            const entry = document.createElement('span');
            const buyer = document.createElement('b');
            buyer.textContent = purchase.buyer;
            const stars = purchase.stars > 0 ? ' ' + '★'.repeat(purchase.stars) : '';
            entry.append(buyer, ' vừa mua thiệp ' + purchase.sceneTitle + stars);
            group.append(entry);
        }
        ticker.replaceChildren(group, group.cloneNode(true));
    }

    function renderLeaderboard(entries) {
        leaderboard.replaceChildren(...entries.map((entry, index) => {
            const row = document.createElement('li');
            const rank = document.createElement('span');
            rank.className = 'r';
            rank.textContent = String(index + 1);
            const name = document.createElement('span');
            name.className = 'nm';
            name.textContent = entry.buyer;
            const total = document.createElement('b');
            total.className = 'v';
            total.textContent = entry.cardCount + ' thiệp';
            row.append(rank, name, total);
            return row;
        }));
        leaderboard.hidden = entries.length === 0;
        empty.hidden = entries.length > 0;
    }

    function renderProgress(row, {goldScenes, holoScenes, sharedScenes}) {
        const gold = goldScenes.length;
        const holo = holoScenes.length;
        [gold, holo].forEach((count, tierIndex) => {
            row.querySelectorAll(tierIndex === 0 ? '.s4' : '.s5').forEach((slot, index) => {
                slot.classList.toggle('on', index < count);
                slot.textContent = index < count ? '★' : '';
            });
        });
        row.querySelector('.gc').textContent = (gold + holo) + '/5';
        const missing = [];
        if (gold < 3) missing.push((3 - gold) + ' thiệp 49k');
        if (holo < 2) missing.push((2 - holo) + ' thiệp 99k');
        row.querySelector('.gm').textContent = missing.length ? 'Còn thiếu ' + missing.join(' và ') : 'Đã gom đủ bộ';
        const detail = document.createElement('section');
        const title = document.createElement('strong');
        title.textContent = row.querySelector('.gn').textContent;
        detail.append(title);
        for (const [label, scenes] of [['49k', goldScenes], ['99k', holoScenes]]) {
            const line = document.createElement('div');
            line.textContent = label + ' · ' + (scenes.join(', ') || 'Chưa có cảnh được tính');
            detail.append(line);
        }
        if (sharedScenes.length) {
            const note = document.createElement('div');
            note.textContent = 'Cảnh có ở cả hai gói, tối đa một ô mỗi cảnh · ' + sharedScenes.join(', ');
            detail.append(note);
        }
        return detail;
    }

    function renderCollections(modelProgress, gamingProgress) {
        progressScenes.replaceChildren(renderProgress(model, modelProgress), renderProgress(gaming, gamingProgress));
    }

    async function refresh() {
        const version = ++activityVersion;
        try {
            const response = await fetch('/api/home/activity', {cache: 'no-store'});
            if (!response.ok) return;
            const data = await response.json();
            if (version !== activityVersion) return;
            if (JSON.stringify(data.recentPurchases) !== JSON.stringify(purchases)) {
                purchases = data.recentPurchases;
                renderPurchases();
            }
            renderLeaderboard(data.leaderboard);
            renderCollections(data.modelCollection, data.gamingCollection);
        } catch {
            // Giữ trạng thái lần tải trước nếu mất kết nối.
        }
    }

    window.addEventListener('checkout:paid', refresh);
    window.addEventListener('account:changed', event => {
        if (!event.detail) {
            renderCollections(emptyProgress, emptyProgress);
        }
        refresh();
    });
    window.setInterval(() => { if (!document.hidden) refresh(); }, 30000);
    renderCollections(emptyProgress, emptyProgress);
    refresh();
}

loadHome();
setupHomeActivity();
