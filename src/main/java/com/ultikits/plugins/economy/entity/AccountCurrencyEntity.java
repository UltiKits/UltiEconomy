package com.ultikits.plugins.economy.entity;

import com.ultikits.ultitools.abstracts.data.BaseDataEntity;
import com.ultikits.ultitools.annotations.Column;
import com.ultikits.ultitools.annotations.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Which currency the balances in {@code economy_accounts} are in (UltiKits/UltiEconomy#72). An account
 * row does not say, and {@code currencies.yml} can be edited, so the database keeps its own record. The
 * table holds at most one row, whose {@code id} is fixed.
 */
@Table("economy_account_currency")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class AccountCurrencyEntity extends BaseDataEntity<String> {

    @Column("currency_id")
    private String currencyId;
}
