package dev.nexgens.common;

import dev.nexgens.common.economy.EconomyConfigLoader;
import dev.nexgens.common.economy.EconomyLedger;
import dev.nexgens.common.economy.EconomyMoney;
import dev.nexgens.common.economy.EconomySettings;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class EconomyCoreTest {
    @Test
    void parsesAndFormatsConfiguredCurrencyWithoutFloatingPoint() {
        EconomySettings settings = EconomySettings.defaults();
        assertEquals(123_456L, EconomyMoney.parse("1,234.56", settings).orElseThrow());
        assertEquals("$1,234.56", EconomyMoney.format(123_456L, settings));
        assertTrue(EconomyMoney.parse("-1.00", settings).isEmpty());
        assertTrue(EconomyMoney.parse("1.001", settings).isEmpty());
        assertTrue(EconomyMoney.parse("12,34.56", settings).isEmpty());
        assertTrue(EconomyMoney.parse("1,,234.56", settings).isEmpty());
        assertEquals(0L, EconomyMoney.parse("0.00", settings, true).orElseThrow());
        assertTrue(EconomyMoney.parse("0.00", settings).isEmpty());
    }

    @Test
    void supportsStartingAccountsDepositsWithdrawalsAndTransfers() {
        HashMap<UUID, Long> balances = new HashMap<>();
        AtomicInteger dirtyCalls = new AtomicInteger();
        EconomyLedger ledger = new EconomyLedger(balances, EconomySettings::defaults,
                dirtyCalls::incrementAndGet, () -> { });
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();

        assertEquals(1_000L, ledger.getBalance(alice));
        ledger.ensureAccount(alice);
        ledger.ensureAccount(bob);
        assertTrue(ledger.deposit(alice, 500L));
        assertTrue(ledger.transfer(alice, bob, 1_250L));
        assertEquals(250L, ledger.getBalance(alice));
        assertEquals(2_250L, ledger.getBalance(bob));
        assertFalse(ledger.withdraw(alice, 251L));
        assertTrue(dirtyCalls.get() >= 3);
    }

    @Test
    void invalidConfiguredStartingBalanceFallsBackToTenUnitsAtSelectedPrecision(@TempDir Path directory)
            throws IOException {
        Path configDirectory = directory.resolve("nexgens");
        Files.createDirectories(configDirectory);
        Files.writeString(configDirectory.resolve("economy.properties"),
                "decimal-places=3\ncurrency-symbol=€\nstarting-balance=not-a-number\n");
        EconomySettings settings = EconomyConfigLoader.load(directory, message -> { });
        assertEquals(10_000L, settings.startingBalanceMinorUnits());
        assertEquals("€", settings.currencySymbol());
    }

    @Test
    void apiRejectsOffThreadAccess() {
        EconomyLedger ledger = new EconomyLedger(new HashMap<>(), EconomySettings::defaults,
                () -> { }, () -> { throw new IllegalStateException("off-thread"); });
        assertThrows(IllegalStateException.class, () -> ledger.getBalance(UUID.randomUUID()));
    }
}
