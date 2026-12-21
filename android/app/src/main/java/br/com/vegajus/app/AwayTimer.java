package br.com.vegajus.app;

/** Conta quanto tempo o app passou em segundo plano. Recebe o relógio de fora: {@code elapsedRealtime}, que anda com o aparelho dormindo. */
final class AwayTimer {

    private final long limitMs;
    private Long leftAt;

    AwayTimer(long limitMs) {
        this.limitMs = limitMs;
    }

    void left(long now) {
        leftAt = now;
    }

    /** A volta passou do limite? Cada saída conta uma vez. */
    boolean returnedLate(long now) {
        boolean late = leftAt != null && now - leftAt >= limitMs;
        leftAt = null;
        return late;
    }
}
