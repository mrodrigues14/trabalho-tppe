package supercompras;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class Rateio {

    private Rateio() {
    }

    static <K extends Comparable<? super K>> Map<K, BigInteger> repartir(BigInteger total, Map<K, BigInteger> pesos) {
        BigInteger somaPesos = somar(pesos);
        if (total.signum() < 0 || somaPesos.signum() < 0 || (somaPesos.signum() == 0 && total.signum() != 0)) {
            throw new IllegalArgumentException("rateio impossível: total ou pesos inválidos");
        }
        Map<K, BigInteger> partes = new TreeMap<>();
        Map<K, BigInteger> restos = new TreeMap<>();
        for (Map.Entry<K, BigInteger> peso : pesos.entrySet()) {
            BigInteger[] divisao = somaPesos.signum() == 0
                    ? new BigInteger[] {BigInteger.ZERO, BigInteger.ZERO}
                    : total.multiply(peso.getValue()).divideAndRemainder(somaPesos);
            partes.put(peso.getKey(), divisao[0]);
            restos.put(peso.getKey(), divisao[1]);
        }
        int sobra = total.subtract(somar(partes)).intValueExact();
        assert sobra >= 0 && sobra <= partes.size() : "sobra de centavos fora do esperado";
        List<K> prioridade = new ArrayList<>(partes.keySet());
        prioridade.sort(Comparator.<K, BigInteger>comparing(restos::get).reversed()
                .thenComparing(Comparator.naturalOrder()));
        for (int i = 0; i < sobra; i++) {
            partes.merge(prioridade.get(i), BigInteger.ONE, BigInteger::add);
        }
        assert somar(partes).equals(total) : "rateio criou ou perdeu centavos";
        return Collections.unmodifiableMap(partes);
    }

    private static BigInteger somar(Map<?, BigInteger> valores) {
        BigInteger soma = BigInteger.ZERO;
        for (BigInteger v : valores.values()) {
            soma = soma.add(v);
        }
        return soma;
    }
}
