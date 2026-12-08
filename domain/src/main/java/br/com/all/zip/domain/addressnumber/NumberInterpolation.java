package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.GeoPoint;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Estima a posição de um número entre dois números conhecidos do mesmo lado da rua,
 * proporcionalmente à numeração (a numeração brasileira costuma seguir a distância).
 */
public final class NumberInterpolation {

    private NumberInterpolation() {
    }

    public static GeoPoint between(NumberedPoint lower, NumberedPoint upper, int number) {
        if (!(lower.number() < number && number < upper.number())) {
            throw new IllegalArgumentException(
                    "Number " + number + " is not between " + lower.number() + " and " + upper.number());
        }
        var fraction = BigDecimal.valueOf(number - lower.number())
                .divide(BigDecimal.valueOf(upper.number() - lower.number()), 10, RoundingMode.HALF_UP);
        return new GeoPoint(lerp(lower.location().latitude(), upper.location().latitude(), fraction),
                lerp(lower.location().longitude(), upper.location().longitude(), fraction));
    }

    private static BigDecimal lerp(BigDecimal from, BigDecimal to, BigDecimal fraction) {
        return from.add(to.subtract(from).multiply(fraction)).setScale(7, RoundingMode.HALF_UP);
    }

    /** Parte numérica inicial ("120A" → 120); vazio, "SN" ou zero → nulo. */
    public static Integer parseNumber(String raw) {
        if (raw == null) {
            return null;
        }
        var digits = raw.strip().replaceFirst("^(\\d+).*$", "$1");
        if (digits.isEmpty() || !digits.chars().allMatch(Character::isDigit) || digits.length() > 9) {
            return null;
        }
        var value = Integer.parseInt(digits);
        return value > 0 ? value : null;
    }
}
