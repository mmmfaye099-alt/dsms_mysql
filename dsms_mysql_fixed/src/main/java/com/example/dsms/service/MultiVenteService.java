package com.example.dsms.service;

import com.example.dsms.dakar.repository.VenteRepositoryDakar;
import com.example.dsms.model.Vente;
import com.example.dsms.stl.repository.VenteRepositoryStl;
import com.example.dsms.thies.repository.VenteRepositoryThies;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MultiVenteService {

    private final VenteRepositoryDakar repoDakar;
    private final VenteRepositoryThies repoThies;
    private final VenteRepositoryStl repoStl;

    public MultiVenteService(VenteRepositoryDakar repoDakar,
                             VenteRepositoryThies repoThies,
                             VenteRepositoryStl repoStl) {
        this.repoDakar = repoDakar;
        this.repoThies = repoThies;
        this.repoStl = repoStl;
    }

    /* ----------------------
       Lecture consolidée
       ---------------------- */
    public List<Vente> findAll() {
        List<Vente> combined = new ArrayList<>();
        combined.addAll(repoDakar.findAll());
        combined.addAll(repoThies.findAll());
        combined.addAll(repoStl.findAll());

        // Déduplication par id -> garder la version la plus récente (updatedAt)
        Map<String, Vente> byId = new LinkedHashMap<>();
        for (Vente v : combined) {
            if (v == null || v.getId() == null) continue;
            Vente existing = byId.get(v.getId());
            if (existing == null) {
                byId.put(v.getId(), v);
            } else {
                if (v.getUpdatedAt() != null) {
                    if (existing.getUpdatedAt() == null || v.getUpdatedAt().isAfter(existing.getUpdatedAt())) {
                        byId.put(v.getId(), v);
                    }
                }
            }
        }
        return new ArrayList<>(byId.values());
    }

    public List<Vente> findByRegion(String region) {
        if (region == null) return findAll();
        switch (region.trim().toLowerCase()) {
            case "dakar": return repoDakar.findAll();
            case "thies":
            case "thiès": return repoThies.findAll();
            case "stlouis":
            case "st-louis":
            case "stl": return repoStl.findAll();
            default: return Collections.emptyList();
        }
    }

    /* ----------------------
       Sauvegarde / update dans une région spécifique
       ---------------------- */

    @Transactional
    public Vente saveToRegionDakar(Vente v) {
        return saveOrUpdate(repoDakar, v);
    }

    @Transactional
    public Vente saveToRegionThies(Vente v) {
        return saveOrUpdate(repoThies, v);
    }

    @Transactional
    public Vente saveToRegionStl(Vente v) {
        return saveOrUpdate(repoStl, v);
    }

    /**
     * Sauvegarde dans la région donnée (utilisé par contrôleurs).
     * region attendu : "dakar", "thies", "stlouis" (insensible à la casse)
     */
    public Vente saveToRegion(Vente v, String region) {
        if (v == null) return null;
        if (v.getId() == null || v.getId().isEmpty()) {
            v.setId(UUID.randomUUID().toString());
        }
        String r = (region == null) ? "dakar" : region.trim().toLowerCase();
        switch (r) {
            case "thies":
            case "thiès": return saveToRegionThies(v);
            case "stl":
            case "st-louis":
            case "stlouis": return saveToRegionStl(v);
            case "dakar":
            default: return saveToRegionDakar(v);
        }
    }

    /* ----------------------
       Helpers : saveOrUpdate avec LWW (compare updatedAt)
       ---------------------- */

    private Vente saveOrUpdate(org.springframework.data.jpa.repository.JpaRepository<Vente, String> repo, Vente v) {
        if (v.getId() == null || v.getId().isEmpty()) {
            v.setId(UUID.randomUUID().toString());
        }
        Optional<Vente> opt = repo.findById(v.getId());
        if (opt.isPresent()) {
            Vente existing = opt.get();
            // Last-Write-Wins : on update si la source est plus récente
            if (v.getUpdatedAt() != null &&
                    (existing.getUpdatedAt() == null || v.getUpdatedAt().isAfter(existing.getUpdatedAt()))) {
                copyFields(existing, v);
                return repo.save(existing);
            }
            return existing;
        } else {
            return repo.save(v);
        }
    }

    private void copyFields(Vente target, Vente source) {
        // On copie uniquement les champs métiers
        target.setProduit(source.getProduit());
        target.setMontant(source.getMontant());
        target.setRegion(source.getRegion());
        target.setDateVente(source.getDateVente());
        target.setUpdatedAt(source.getUpdatedAt());
    }

    /* ----------------------
       Existence rapide
       ---------------------- */
    public boolean existsInRegion(String id, String region) {
        if (id == null) return false;
        switch ((region == null) ? "dakar" : region.trim().toLowerCase()) {
            case "thies":
            case "thiès": return repoThies.existsById(id);
            case "stl":
            case "st-louis":
            case "stlouis": return repoStl.existsById(id);
            case "dakar":
            default: return repoDakar.existsById(id);
        }
    }
}
