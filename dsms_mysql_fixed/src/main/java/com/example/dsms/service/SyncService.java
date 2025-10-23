//package com.example.dsms.service;
//
//import com.example.dsms.model.Vente;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.List;
//import java.util.UUID;
//
//@Service
//public class SyncService {
//
//    private final MultiVenteService multiVenteService;
//
//    public SyncService(MultiVenteService multiVenteService) {
//        this.multiVenteService = multiVenteService;
//    }
//
//    /**
//     * Synchronisation complète entre toutes les régions :
//     * - Dakar ↔ Thiès ↔ Saint-Louis
//     * - Utilise la règle Last-Write-Wins (updatedAt le plus récent)
//     */
//    @Transactional
//    public void syncAll() {
//        List<Vente> allVentes = multiVenteService.findAll();
//
//        for (Vente v : allVentes) {
//            // ✅ Synchroniser vers Dakar
//            Vente venteDakar = findById("dakar", v.getId());
//            if (venteDakar == null || isNewer(v, venteDakar)) {
//                multiVenteService.saveToRegion(v, "dakar");
//            }
//
//            // ✅ Synchroniser vers Thiès
//            Vente venteThies = findById("thies", v.getId());
//            if (venteThies == null || isNewer(v, venteThies)) {
//                multiVenteService.saveToRegion(v, "thies");
//            }
//
//            // ✅ Synchroniser vers Saint-Louis
//            Vente venteStl = findById("stlouis", v.getId());
//            if (venteStl == null || isNewer(v, venteStl)) {
//                multiVenteService.saveToRegion(v, "stlouis");
//            }
//        }
//    }
//
//    /**
//     * Ajoute une vente dans une région et synchronise immédiatement avec les autres.
//     */
//    @Transactional
//    public void addAndSync(Vente vente, String region) {
//        if (vente.getId() == null || vente.getId().isEmpty()) {
//            vente.setId(UUID.randomUUID().toString());
//        }
//
//        // Sauvegarder dans la région d’origine
//        multiVenteService.saveToRegion(vente, region);
//
//        // Synchroniser les autres
//        syncAll();
//    }
//
//    // ---------- Méthodes utilitaires ----------
//
//    private Vente findById(String region, String id) {
//        return multiVenteService.findByRegion(region)
//                .stream()
//                .filter(v -> v.getId().equals(id))
//                .findFirst()
//                .orElse(null);
//    }
//
//    private boolean isNewer(Vente newVente, Vente oldVente) {
//        if (newVente.getUpdatedAt() == null) return false;
//        if (oldVente.getUpdatedAt() == null) return true;
//        return newVente.getUpdatedAt().isAfter(oldVente.getUpdatedAt());
//    }
//}


package com.example.dsms.service;

import com.example.dsms.model.Vente;
import com.example.dsms.dakar.repository.VenteRepositoryDakar;
import com.example.dsms.thies.repository.VenteRepositoryThies;
import com.example.dsms.stl.repository.VenteRepositoryStl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SyncService {

    private final MultiVenteService multiVenteService;
    private final VenteRepositoryDakar repoDakar;
    private final VenteRepositoryThies repoThies;
    private final VenteRepositoryStl repoStl;

    public SyncService(MultiVenteService multiVenteService,
                       VenteRepositoryDakar repoDakar,
                       VenteRepositoryThies repoThies,
                       VenteRepositoryStl repoStl) {
        this.multiVenteService = multiVenteService;
        this.repoDakar = repoDakar;
        this.repoThies = repoThies;
        this.repoStl = repoStl;
    }

    // -------------------------
    // Ajouter une vente et synchroniser toutes les régions
    // -------------------------
    @Transactional
    public void addAndSync(Vente vente, String region) {
        if (vente.getId() == null || vente.getId().isEmpty()) {
            vente.setId(UUID.randomUUID().toString());
        }
        multiVenteService.saveToRegion(vente, region); // ajout dans la région choisie
        syncAllRegions(); // propagation LWW
    }

    // -------------------------
    // Synchroniser toutes les bases entre elles
    // -------------------------
    @Transactional
    public void syncAllRegions() {
        List<Vente> allDakar = repoDakar.findAll();
        List<Vente> allThies = repoThies.findAll();
        List<Vente> allStl = repoStl.findAll();

        // Dakar → Thies et Saint-Louis
        for (Vente v : allDakar) {
            saveOrUpdateRepo(repoThies, v);
            saveOrUpdateRepo(repoStl, v);
        }

        // Thies → Dakar et Saint-Louis
        for (Vente v : allThies) {
            saveOrUpdateRepo(repoDakar, v);
            saveOrUpdateRepo(repoStl, v);
        }

        // Saint-Louis → Dakar et Thies
        for (Vente v : allStl) {
            saveOrUpdateRepo(repoDakar, v);
            saveOrUpdateRepo(repoThies, v);
        }
    }

    // -------------------------
    // Sauvegarde ou met à jour une vente dans un repository selon LWW
    // Compatible Java 8
    // -------------------------
    private void saveOrUpdateRepo(org.springframework.data.jpa.repository.JpaRepository<Vente, String> repo, Vente v) {
        if (v.getId() == null) return; // sécurité

        // Java 8 compatible (remplace ifPresentOrElse)
        if (repo.findById(v.getId()).isPresent()) {
            Vente existing = repo.findById(v.getId()).get();
            if (existing.getUpdatedAt() == null ||
                    (v.getUpdatedAt() != null && v.getUpdatedAt().isAfter(existing.getUpdatedAt()))) {
                copyFields(existing, v);
                repo.save(existing);
            }
        } else {
            repo.save(v);
        }
    }

    // -------------------------
    // Copie des champs métiers
    // -------------------------
    private void copyFields(Vente target, Vente source) {
        target.setProduit(source.getProduit());
        target.setMontant(source.getMontant());
        target.setRegion(source.getRegion());
        target.setDateVente(source.getDateVente());
        target.setUpdatedAt(source.getUpdatedAt());
    }

    public MultiVenteService getMultiVenteService() {
        return multiVenteService;
    }
}
