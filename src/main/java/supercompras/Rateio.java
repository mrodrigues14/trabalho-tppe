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

    static Map<String, BigInteger> repartir(BigInteger total, Map<String, BigInteger> pesos) {
        BigInteger somaPesos = somar(pesos);
        if (total.signum() < 0 || somaPesos.signum() < 0 || (somaPesos.signum() == 0 && total.signum() != 0)) {
            throw new IllegalArgumentException("rateio impossível: total ou pesos inválidos");
        }
        Map<String, BigInteger> partes = new TreeMap<>();
        Map<String, BigInteger> restos = new TreeMap<>();
        for (Map.Entry<String, BigInteger> peso : pesos.entrySet()) {
            BigInteger[] divisao = somaPesos.signum() == 0
                    ? new BigInteger[] {BigInteger.ZERO, BigInteger.ZERO}
                    : total.multiply(peso.getValue()).divideAndRemainder(somaPesos);
            partes.put(peso.getKey(), divisao[0]);
            restos.put(peso.getKey(), divisao[1]);
        }
        int sobra = total.subtract(somar(partes)).intValueExact();
        assert sobra >= 0 && sobra <= partes.size() : "sobra de centavos fora do esperado";
        List<String> prioridade = new ArrayList<>(partes.keySet());
        prioridade.sort(Comparator.<String, BigInteger>comparing(restos::get).reversed()
                .thenComparing(Comparator.naturalOrder()));
        for (int i = 0; i < sobra; i++) {
            partes.merge(prioridade.get(i), BigInteger.ONE, BigInteger::add);
        }
        assert somar(partes).equals(total) : "rateio criou ou perdeu centavos";
        return Collections.unmodifiableMap(partes);
    }

    private static BigInteger somar(Map<String, BigInteger> valores) {
        BigInteger soma = BigInteger.ZERO;
        for (BigInteger v : valores.values()) {
            soma = soma.add(v);
        }
        return soma;
    }
}
