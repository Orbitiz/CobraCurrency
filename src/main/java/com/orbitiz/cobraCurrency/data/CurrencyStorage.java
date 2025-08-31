package com.orbitiz.cobraCurrency.data;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CurrencyStorage {

    Map<UUID, Long> loadAllVotingCoins() throws Exception;

    void setVoting(UUID uuid, long value) throws Exception;

    default void setVotingBatch(Map<UUID, Long> values) throws Exception { /* optional */ }

    List<LeaderboardEntry> getTopVotingCoins(int limit) throws Exception;

    void close();

    record LeaderboardEntry(UUID uuid, long amount) {}
}
