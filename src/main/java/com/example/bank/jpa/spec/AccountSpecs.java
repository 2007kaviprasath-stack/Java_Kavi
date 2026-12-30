package com.example.bank.jpa.spec;

import com.example.bank.jpa.entity.AccountEntity;
import com.example.bank.jpa.entity.CurrentAccountEntity;
import com.example.bank.jpa.entity.SavingsAccountEntity;
import org.springframework.data.jpa.domain.Specification;

public final class AccountSpecs {

    private AccountSpecs() {
    }

    public static Specification<AccountEntity> hasType(String type) {
        if (type == null || type.isBlank()) {
            return Specification.where(null);
        }

        Class<? extends AccountEntity> cls;
        if ("SAVINGS".equalsIgnoreCase(type)) {
            cls = SavingsAccountEntity.class;
        } else if ("CURRENT".equalsIgnoreCase(type)) {
            cls = CurrentAccountEntity.class;
        } else {
            throw new IllegalArgumentException("Unknown account type: " + type);
        }

        return (root, query, cb) -> cb.equal(root.type(), cls);
    }

    public static Specification<AccountEntity> hasCustomer(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            return Specification.where(null);
        }

        return (root, query, cb) ->
                cb.equal(root.get("customer").get("id"), customerId);
    }

    public static Specification<AccountEntity> minBalance(Double min) {
        if (min == null) {
            return Specification.where(null);
        }

        return (root, query, cb) -> cb.ge(root.get("balance"), min);
    }

    public static Specification<AccountEntity> searchNumber(String term) {
        if (term == null || term.isBlank()) {
            return Specification.where(null);
        }

        String like = "%" + term.trim().toLowerCase() + "%";
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("accountNumber")), like);
    }
}
