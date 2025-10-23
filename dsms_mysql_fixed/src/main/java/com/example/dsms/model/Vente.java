package com.example.dsms.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entité représentant une vente (multi-base).
 * Compatible avec MySQL et stocke les UUID sous forme de texte.
 */
@Entity
@Table(name = "vente")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Vente {

    @Id
    @Column(length = 36, nullable = false, unique = true)
    private String id; // UUID stocké comme texte (VARCHAR(36))

    private LocalDate dateVente;

    private Double montant;

    private String produit;

    private String region;

    private LocalDateTime updatedAt;

    // ---------- Gestion automatique des dates ----------

    @PrePersist
    public void onCreate() {
        if (this.id == null || this.id.isEmpty()) {
            this.id = UUID.randomUUID().toString(); // ✅ généré en String
        }
        if (this.dateVente == null) {
            this.dateVente = LocalDate.now();
        }
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
