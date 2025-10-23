package com.example.dsms.controller;

import com.example.dsms.model.Vente;
import com.example.dsms.service.MultiVenteService;
import com.example.dsms.service.SyncService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class WebController {

    private final MultiVenteService multiVenteService;
    private final SyncService syncService;

    public WebController(MultiVenteService multiVenteService, SyncService syncService) {
        this.multiVenteService = multiVenteService;
        this.syncService = syncService;
    }

    // ✅ Page principale : affiche toutes les ventes consolidées
    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("ventes", multiVenteService.findAll());
        model.addAttribute("vente", new Vente());
        return "index";
    }

    // ✅ Ajout d’une vente + synchronisation automatique
    @PostMapping("/add")
    public String addVente(@ModelAttribute Vente vente, @RequestParam("region") String region) {
        syncService.addAndSync(vente, region); // on passe par SyncService (plus de syncAllRegions ici)
        return "redirect:/";
    }

}
