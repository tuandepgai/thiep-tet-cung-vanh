package vn.thiep_tet_cung_vanh.home.dto;

import java.util.List;

public record HomeActivity(List<Purchase> recentPurchases, List<Buyer> leaderboard,
                           Progress modelCollection, Progress gamingCollection) {
    public record Purchase(String buyer, String sceneTitle, int stars) {}

    public record Buyer(String buyer, long cardCount) {}

    public record Progress(List<String> goldScenes, List<String> holoScenes, List<String> sharedScenes) {
        public int getGold() {
            return goldScenes.size();
        }

        public int getHolo() {
            return holoScenes.size();
        }

        public static Progress empty() {
            return new Progress(List.of(), List.of(), List.of());
        }
    }

    public static HomeActivity empty() {
        var progress = Progress.empty();
        return new HomeActivity(List.of(), List.of(), progress, progress);
    }
}
