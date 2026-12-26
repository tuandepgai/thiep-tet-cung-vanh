package vn.thiep_tet_cung_vanh.home.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.thiep_tet_cung_vanh.checkout.repository.CheckoutOrderItemRepository;
import vn.thiep_tet_cung_vanh.checkout.repository.CheckoutOrderItemRepository.CollectionScene;
import vn.thiep_tet_cung_vanh.home.dto.HomeActivity;
import vn.thiep_tet_cung_vanh.home.service.HomeActivityService;

@Service
@Profile("!preview")
class JpaHomeActivityService implements HomeActivityService {
    private static final Pattern WORD_GAP = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private final CheckoutOrderItemRepository orders;

    JpaHomeActivityService(CheckoutOrderItemRepository orders) {
        this.orders = orders;
    }

    @Override
    @Transactional(readOnly = true)
    public HomeActivity load(String username) {
        var recent = orders.findRecentPurchases(PageRequest.of(0, 8)).stream()
                .map(row -> new HomeActivity.Purchase(mask(row.getDisplayName()), row.getSceneTitle(), row.getStars()))
                .toList();
        var leaderboard = orders.rankBuyers(PageRequest.of(0, 5)).stream()
                .map(row -> new HomeActivity.Buyer(mask(row.getDisplayName()), row.getCardCount())).toList();
        List<CollectionScene> scenes = username == null ? List.of() : orders.findPaidCollectionScenes(username);
        var gaming = scenes.stream().filter(scene -> "gaming".equals(scene.getCategory())).toList();
        return new HomeActivity(recent, leaderboard, progress(scenes), progress(gaming));
    }

    private static HomeActivity.Progress progress(List<CollectionScene> scenes) {
        var gold = new TreeMap<String, String>();
        var holo = new TreeMap<String, String>();
        for (var scene : scenes) {
            (scene.getPackageCode() == 49 ? gold : holo).put(scene.getSceneCode(), scene.getSceneTitle());
        }

        // Ưu tiên các cảnh chỉ có ở một gói rồi dùng các cảnh chung để lấp chỗ còn thiếu.
        var shared = gold.keySet().stream().filter(holo::containsKey).map(gold::get).toList();
        var countedGold = new ArrayList<>(gold.keySet().stream()
                .filter(code -> !holo.containsKey(code)).limit(3).map(gold::get).toList());
        var countedHolo = new ArrayList<>(holo.keySet().stream()
                .filter(code -> !gold.containsKey(code)).limit(2).map(holo::get).toList());
        int sharedGold = Math.min(3 - countedGold.size(), shared.size());
        int sharedHolo = Math.min(2 - countedHolo.size(), shared.size() - sharedGold);
        countedGold.addAll(shared.subList(0, sharedGold));
        countedHolo.addAll(shared.subList(sharedGold, sharedGold + sharedHolo));
        return new HomeActivity.Progress(List.copyOf(countedGold), List.copyOf(countedHolo), shared);
    }

    private static String mask(String displayName) {
        return WORD_GAP.splitAsStream(displayName.strip()).filter(word -> !word.isBlank())
                .map(word -> word.substring(0, word.offsetByCodePoints(0, 1)) + "**")
                .reduce((left, right) -> left + " " + right).orElse("Khách");
    }
}
