package com.ultikits.plugins.economy.entity;

import com.ultikits.ultitools.abstracts.data.BaseDataEntity;
import com.ultikits.ultitools.annotations.Column;
import com.ultikits.ultitools.annotations.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * What the wealth tax knows about one player (UltiKits/UltiEconomy#38). The row's {@code id} is the
 * player's UUID. A player has no row until a server with the tax enabled sees them.
 */
@Table("economy_wealth_tax_players")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class WealthTaxPlayerEntity extends BaseDataEntity<String> {

    /** When the player was last seen online; 0 when never. */
    @Column(value = "last_seen", type = "BIGINT")
    private long lastSeen;

    /** Whether the player held the exemption permission then: an offline player's cannot be read. */
    @Column(value = "exempt", type = "BOOLEAN")
    private boolean exempt;

    /** The latest collection that charged this player; written together with the charge. */
    @Column(value = "taxed_cycle", type = "BIGINT")
    private long taxedCycle;

    /** What that collection charged. */
    @Column(value = "taxed_amount", type = "DOUBLE")
    private double taxedAmount;

    /** Collections the player has not been told about yet, and what they took. */
    @Column(value = "notice_count", type = "INT")
    private int noticeCount;

    @Column(value = "notice_cash", type = "DOUBLE")
    private double noticeCash;

    @Column(value = "notice_bank", type = "DOUBLE")
    private double noticeBank;

    /** Changed by every write, so that a write applies only to the row it read. */
    @Column(value = "version", type = "BIGINT")
    private long version;
}
