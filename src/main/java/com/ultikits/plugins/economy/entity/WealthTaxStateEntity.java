package com.ultikits.plugins.economy.entity;

import com.ultikits.ultitools.abstracts.data.BaseDataEntity;
import com.ultikits.ultitools.annotations.Column;
import com.ultikits.ultitools.annotations.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * When the wealth tax was last collected (UltiKits/UltiEconomy#38). At most one row, whose {@code id} is
 * fixed, shared by every server that uses this database. Times are {@code System.currentTimeMillis()}.
 */
@Table("economy_wealth_tax")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class WealthTaxStateEntity extends BaseDataEntity<String> {

    /** Number of the latest collection; 0 until the first one starts. */
    @Column(value = "cycle", type = "BIGINT")
    private long cycle;

    /** When that collection started, or when the tax was first enabled. */
    @Column(value = "started_at", type = "BIGINT")
    private long startedAt;

    /** When the collecting server last showed that it is still working. */
    @Column(value = "progress_at", type = "BIGINT")
    private long progressAt;

    /** False while that collection is running, or after a server stopped in the middle of it. */
    @Column(value = "finished", type = "BOOLEAN")
    private boolean finished;

    /** Changed by every write, so that a write applies only to the row it read. */
    @Column(value = "version", type = "BIGINT")
    private long version;
}
