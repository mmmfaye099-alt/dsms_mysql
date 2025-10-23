package com.example.dsms.controller;

import com.example.dsms.model.Vente;
import com.example.dsms.service.MultiVenteService;
import com.example.dsms.service.SyncService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ventes")
public class VenteRestController {

    private final MultiVenteService multiVenteService;
    private final SyncService syncService;

    public VenteRestController(MultiVenteService multiVenteService, SyncService syncService) {
        this.multiVenteService = multiVenteService;
        this.syncService = syncService;
    }

    // ✅ Récupère toutes les ventes consolidées
    @GetMapping
    public List<Vente> getAll() {
        return multiVenteService.findAll();
    }

    // ✅ Récupère les ventes d’une région
    @GetMapping("/{region}")
    public List<Vente> getByRegion(@PathVariable String region) {
        return multiVenteService.findByRegion(region);
    }

    // ✅ Ajoute une vente dans une région et synchronise automatiquement
    @PostMapping("/{region}")
    public String addVente(@RequestBody Vente vente, @PathVariable String region) {
        syncService.addAndSync(vente, region);
        return "Vente ajoutée et synchronisée avec succès";
    }

    // ✅ Lance une synchronisation manuelle
    @PostMapping("/sync")
    public String syncAll() {
        syncService.syncAllRegions();
        return "Synchronisation complète effectuée avec succès";
    }
}
