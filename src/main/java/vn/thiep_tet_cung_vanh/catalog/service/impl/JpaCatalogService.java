package vn.thiep_tet_cung_vanh.catalog.service.impl;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.thiep_tet_cung_vanh.catalog.configuration.CatalogConfiguration;
import vn.thiep_tet_cung_vanh.catalog.dto.CardCatalog;
import vn.thiep_tet_cung_vanh.catalog.repository.CardPackageRepository;
import vn.thiep_tet_cung_vanh.catalog.repository.CardSceneRepository;
import vn.thiep_tet_cung_vanh.catalog.service.CatalogService;

@Service
@Profile("!preview")
class JpaCatalogService implements CatalogService, ApplicationRunner {
    private final CardPackageRepository packages;
    private final CardSceneRepository scenes;

    JpaCatalogService(CardPackageRepository packages, CardSceneRepository scenes) {
        this.packages = packages;
        this.scenes = scenes;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var initial = CatalogConfiguration.initial();
        for (var item : initial.packages()) {
            packages.insertInitial(item.code(), item.priceVnd(), item.label(), item.description(),
                    item.minStars(), item.maxStars(), item.randomDraw());
        }
        for (int order = 0; order < initial.scenes().size(); order++) {
            var item = initial.scenes().get(order);
            scenes.insertInitial(item.code(), item.title(), item.category(), item.rare(), order);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CardCatalog getCatalog() {
        var activePackages = packages.findAllByActiveTrueOrderByCode().stream()
                .map(item -> new CardCatalog.CardPackage(item.code(), item.priceVnd(), item.label(),
                        item.description(), item.minStars(), item.maxStars(), item.randomDraw())).toList();
        var activeScenes = scenes.findAllByActiveTrueOrderBySortOrderAscCodeAsc().stream()
                .map(item -> new CardCatalog.Scene(item.code(), item.title(), item.category(), item.rare())).toList();
        return new CardCatalog(activePackages, activeScenes, CatalogConfiguration.EVERYDAY_PERCENT);
    }
}
