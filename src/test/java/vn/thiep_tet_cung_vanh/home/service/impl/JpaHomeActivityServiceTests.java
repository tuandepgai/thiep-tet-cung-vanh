package vn.thiep_tet_cung_vanh.home.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.thiep_tet_cung_vanh.checkout.repository.CheckoutOrderItemRepository;
import vn.thiep_tet_cung_vanh.checkout.repository.CheckoutOrderItemRepository.CollectionScene;

class JpaHomeActivityServiceTests {
    @Test
    void sharedSceneFillsOneSlotAndGamingProgressOnlyCountsGamingScenes() {
        var orders = mock(CheckoutOrderItemRepository.class);
        when(orders.findPaidCollectionScenes("buyer")).thenReturn(List.of(
                new Scene(49, "G3", "Cảnh game thủ", "gaming"),
                new Scene(49, "V2", "Lì xì đầu năm", "everyday"),
                new Scene(49, "V3", "Lái xe đi chúc Tết", "everyday"),
                new Scene(99, "V3", "Lái xe đi chúc Tết", "everyday"),
                new Scene(99, "V5", "Hồi chiều trời mưa", "everyday")
        ));

        var activity = new JpaHomeActivityService(orders).load("buyer");

        assertThat(activity.modelCollection().goldScenes())
                .containsExactly("Cảnh game thủ", "Lì xì đầu năm", "Lái xe đi chúc Tết");
        assertThat(activity.modelCollection().holoScenes()).containsExactly("Hồi chiều trời mưa");
        assertThat(activity.modelCollection().sharedScenes()).containsExactly("Lái xe đi chúc Tết");
        assertThat(activity.gamingCollection().goldScenes()).containsExactly("Cảnh game thủ");
        assertThat(activity.gamingCollection().holoScenes()).isEmpty();
    }

    private record Scene(int getPackageCode, String getSceneCode, String getSceneTitle, String getCategory)
            implements CollectionScene {}
}
