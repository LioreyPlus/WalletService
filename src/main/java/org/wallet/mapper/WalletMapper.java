package org.wallet.mapper;

import org.springframework.stereotype.Component;
import org.wallet.dto.WalletResponse;
import org.wallet.entity.Wallet;

@Component
public class WalletMapper {

    public WalletResponse toResponse(Wallet wallet) {
        if (wallet == null) {
            return null;
        }

        return new WalletResponse(
                wallet.getId(),
                wallet.getBalance(),
                wallet.getUpdatedAt()
        );
    }
}