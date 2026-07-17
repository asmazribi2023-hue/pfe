package com.example.EcolePrimaire.repositories;

import com.example.EcolePrimaire.entities.TransactionEntity;
import com.example.EcolePrimaire.entities.StatutTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<TransactionEntity, Long> {
    List<TransactionEntity> findByParentId(Long parentId);
    List<TransactionEntity> findByStatut(StatutTransaction statut);
    TransactionEntity findByFactureId(Long factureId);
    TransactionEntity findByNumeroTransaction(String numeroTransaction);
}
