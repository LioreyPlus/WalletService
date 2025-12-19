package org.wallet.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.wallet.entity.Wallet;

import java.util.UUID;

@RepositoryRestResource(collectionResourceRel = "wallets", path = "wallets")
public interface WalletRepository extends JpaRepository<Wallet, UUID> {
}