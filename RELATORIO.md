# Relatório do grupo: Compras Coletivas de Supermercado

**Grupo:** TDD na pratica. 
**Integrantes:** Matheus Rodrigues, 222007012, @mrodrigues14. Trabalho feito individualmente.

Como rodar: baixar os três `.jar` de `libs/LEIAME.txt` e executar `./test.sh` (103 testes, Java 17, `-ea`).

## 1. Visão geral da arquitetura

**Antes:** uma única classe `SistemaCompras` com campos públicos e estado estático fazia tudo em um método de 90 linhas: guardava o mapa do chamador sem validar, cotava em `double`, ignorava o frete na escolha, comprava sem fail-over e dividia o frete por igual. O repositório JDBC concatenava SQL, engolia `SQLException` com `printStackTrace` e não fechava nenhum recurso.

**Depois:** `SistemaCompras` virou uma fachada que só orquestra a rodada. Cada responsabilidade foi para uma classe pequena, todas package-private (o contrato público não mudou):

```
receberLista ─► ValidadorEntrada (barricada: CompradorId, Sku + cópia única) ─► listas pendentes
fecharRodada ─► lote imutável ─► Cotador ─► List<Cotacao> ordenada (total, nome)
             ─► ExecutorCompra (fail-over) ─► CompraConfirmada
             ─► Fracionamento + Rateio (maior resto em centavos) ─► Pedido imutável
             ─► salvarTodos (acumula falhas) ─► PedidoRepositorio
Apoio: Dinheiro (escala 2, HALF_EVEN), LogSeguro (uma linha, sem entrada bruta),
       CompradorId e Sku (tipos fortes: só existem se válidos)
PedidoRepositorioJdbc: PreparedStatement, transação, try-with-resources
```

## 2. Code smells e refatorações

| # | Smell encontrado (nome do catálogo) | Onde estava | Refatoração aplicada (nome) | Teste que protegeu | Commit |
|---|---|---|---|---|---|
| 1 | Campos públicos (Public Field) | `SistemaCompras.mercados/repo/listas`, `ResultadoRodada.*` | Encapsulate Field | `CaracterizacaoLegadoTest` | fd6d7c9 |
| 2 | Estado estático mutável / código morto | `static int contador` | Remove Dead Code | `CaracterizacaoLegadoTest` | aa7ff49 |
| 3 | Método longo | `fecharRodada` (agrupamento) | Extract Method `agruparLote` | `CaracterizacaoLegadoTest` | 0caa924 |
| 4 | Número mágico e código duplicado | `999999999`, `Math.round(x * 100) / 100.0` repetido | Replace Magic Number with Symbolic Constant, Extract Method | `CaracterizacaoLegadoTest` | adcbb13 |
| 5 | Comentários que mentem | "frete a gente soma depois" (nunca somava) | Remove Comments | `CaracterizacaoLegadoTest` | 9f24a7a |
| 6 | Classe grande / responsabilidades misturadas | validação dentro de `SistemaCompras` | Extract Class `ValidadorEntrada`, `Formatos`, `LogSeguro` | `IdentificadorCompradorTest`, `ListaComprasTest` | a0fbab0, fb690d5 |
| 7 | Responsabilidades misturadas, `null` como sinal | laço de cotação com `vencedor = null`, `precos = null` | Extract Class `Cotador`/`Cotacao`, Replace Null with Optional | `CotacaoTest` | d048b27 |
| 8 | `double` para dinheiro (Primitive Obsession) | totais e valores | Replace Data Value with Object (`Dinheiro`, centavos em `BigInteger`) | `TotalMercadoTest`, `DinheiroTest` | 432c83f |
| 9 | Lógica condicional para ordenar | `if (total < melhorTotal)` | Replace Algorithm por `Comparator` (`MAIS_BARATA_PRIMEIRO`) | `DesempateTest` | 938267b |
| 10 | Método longo | divisão entre compradores | Extract Class `Rateio` e `Fracionamento` | `FracionamentoTest`, `RateioTest` | 7b1f1b2 |
| 11 | Exceção engolida | `catch (Throwable)`, `catch (Exception) { printStackTrace }` | Replace Error Code with Exception (exceções do contrato), Extract Class `ExecutorCompra` | `CompraFailoverTest`, `CotacaoTest` | cb91dd7 |
| 12 | Exposição de estrutura interna, setters | `Pedido.getItens()` devolvia o mapa interno; 9 setters | Encapsulate Collection, Remove Setting Method, Replace Constructor with Factory Method (`novo`, `restaurado`) | `ImutabilidadeTest` | 130f9d3 |
| 13 | Recursos não fechados, SQL concatenado | `PedidoRepositorioJdbc` | Extract Method (`inserirPedido`, `inserirItens`, `lerPedido`, `emTransacao`) | `RepositorioJdbc*Test` | 1635c9d, 130f9d3 |
| 14 | Método longo, lista longa de parâmetros | `Fracionamento.gerarPedidos(cotacao, protocolo, ...)` | Extract Method, Introduce Parameter Object (`CompraConfirmada`) | `FracionamentoTest` | 3940bbb |
| 15 | Obsessão por primitivos (Primitive Obsession) | comprador e SKU como `String` em `SistemaCompras`, `Fracionamento`, `Rateio` e `Formatos` | Replace Primitive with Object (`CompradorId`, `Sku`, criados só por `de(String)`), `Rateio` genérico | `TiposFortesTest` (41b3538) e a suíte inteira | 6ee9d57 |

Os itens 1 a 5, 14 e 15 são refatorações puras (commits `refactor:` que não tocam em teste). Os itens 6 a 13 nasceram junto com a correção de uma regra, porque a estrutura antiga não comportava o comportamento certo.

## 3. TDD: regra por regra

| Regra | Teste(s) que a especificam | Commit vermelho (`test:`) | Commit verde (`feat:`/`fix:`) | Refatoração posterior |
|---|---|---|---|---|
| RN-01 | `IdentificadorCompradorTest` | 6a4c08a | a0fbab0 | fb690d5 (validador ampliado) |
| RN-02 | `ListaComprasTest` | 754ab42 | fb690d5 | |
| RN-03 | `LoteTest` | c6a3d37 | 655fff0 | |
| RN-04 | `CotacaoTest` | 8b97c8a | d048b27 | |
| RN-05 | `TotalMercadoTest`, `DinheiroTest` | a3e7395 | 432c83f | |
| RN-06 | `DesempateTest` | 293ed09 | 938267b | |
| RN-07 | `FracionamentoTest`, `RateioTest` | 02f1720 | 7b1f1b2 | 3940bbb |
| RN-08 | `CompraFailoverTest` | 60903df | cb91dd7 | |
| RN-09 | `FormatoResultadoTest` | 59f014c | (já verde, ver nota) | |
| RN-10 | `EncerramentoRodadaTest` | d3379e0 | f05a81a | |
| RN-11 | `RepositorioJdbcSegurancaTest`, `RepositorioJdbcRobustezTest` | 8fed6f2, 815ac23 | 1635c9d, 319d25a | 130f9d3 |
| RN-12 | `ImutabilidadeTest`, `RepositorioJdbcRobustezTest` | ae400f4 | 130f9d3 | |

**Nota sobre a RN-09:** o teste nasceu verde. Escala 2 e ordenação por comprador já vinham de `Dinheiro` (RN-05) e do `TreeMap` do `Fracionamento` (RN-07). Mantive o teste como especificação e não inventei um commit vermelho artificial.

**Caracterização:** os testes de `CaracterizacaoLegadoTest` que registravam comportamento errado (segunda lista sobrescreve, lista nula ignorada, frete dividido por igual, rodada vazia sem erro) foram removidos no mesmo commit `test:` da regra que os contradiz (754ab42, 02f1720, d3379e0).

## 4. Defesas: técnica, lugar, ataque e teste

| Técnica defensiva | Onde foi aplicada | Problema que evita | Teste que ataca a defesa | Custo / efeito colateral |
|---|---|---|---|---|
| Barricada | `SistemaCompras.receberLista` + `ValidadorEntrada`: tudo que passa daqui é confiável; dentro não se revalida | Lixo e ataques entrando no domínio | `ListaComprasTest` (SKU com `\n`, dígito árabe, tipos errados por heap pollution, 21 itens, mapa infinito) | Lista inteira rejeitada por um item ruim |
| Validação de entrada | `CompradorId.de` e `Sku.de` com `Pattern.matcher().matches()` e classes ASCII explícitas | `find()` ou `$` aceitariam `"ana\n"`; `\d` com Unicode aceitaria `٣` | `IdentificadorCompradorTest.rejeitaIdentificadoresForaDoFormato` | Nenhum relevante |
| Fail fast / pré-condição | `fecharRodada` sem listas lança `IllegalStateException` antes de chamar mercados; `Objects.requireNonNull` nos construtores; `Rateio` recusa total negativo ou peso zero com total positivo | Rodada vazia "bem-sucedida"; NPE tardia longe da causa | `EncerramentoRodadaTest.fecharSemListasPendentes...`, `RateioTest.totalNegativo...` | Quem chama precisa tratar a exceção |
| Asserção | `Rateio` (soma das partes = total, sobra < número de pesos), `Fracionamento` (soma dos pedidos = total do lote) | Erro de programação no algoritmo, não de entrada | `FracionamentoTest.naoCriaNemPerdeCentavos` roda com `-ea` | Desligada sem `-ea`; por isso nunca valida entrada externa |
| Exceção com contexto | `PersistenciaException` com protocolo e mercado, causa = primeira falha, demais em `addSuppressed`; SQL vira `PersistenciaException(causa SQLException)` | Compra paga sem pedido gravado e sem como reconciliar | `EncerramentoRodadaTest.falhaDeUmPedidoNaoImpede...`, `RepositorioJdbcRobustezTest.falhaSqlVira...` | Mensagem de persistência carrega o nome do mercado sem limpar (é exceção, não log) |
| Cópia defensiva / imutabilidade | cópia única da lista (`entrySet` lido uma vez); cópia dos preços e do frete no instante da resposta (`new BigDecimal(unscaled, scale)` descarta subclasses); lote e preços `unmodifiableMap`; `Pedido` e `ResultadoRodada` finais com coleções imutáveis; lista de mercados copiada e sem repetição por identidade | TOCTOU (validar uma coisa e guardar outra), mercado que muda preços depois, chamador que altera o resultado | `ListaComprasTest.mapaQueMudaACadaLeitura...`, `CotacaoTest.precosValemNoInstante...`, `LoteTest`, `ImutabilidadeTest` | Cópias custam memória; aceitável para listas de até 20 itens |
| `try-with-resources` | Todo `Statement`, `PreparedStatement` e `ResultSet` do `PedidoRepositorioJdbc` | Vazamento de cursores, inclusive no caminho de erro | `RepositorioJdbcRobustezTest` (proxy `ConexaoEspiao` conta recursos abertos e `close()` da conexão) | Nenhum |
| Transação e restauração de estado | `emTransacao`: guarda o autocommit, faz commit ou rollback e sempre devolve o modo original | Pedido gravado sem itens; conexão do chamador alterada | `falhaNosItensDesfazOPedidoInteiro`, `preservaAutoCommitDesligado`, `falhaSqlViraPersistencia...ERestauraAutoCommit` | Com autocommit desligado, o commit também confirma trabalho pendente do chamador |
| Não confiar em dado de sistema externo | Chave da tabela `pedido` é um `codigo` gerado pelo banco; o `id` (protocolo do mercado + comprador) é coluna comum e pode repetir | Mercado que repete o protocolo em outra rodada derrubaria a gravação por chave duplicada | `RepositorioJdbcRobustezTest.mesmoProtocoloEmDuasRodadasGravaOsDoisPedidos` | Uma coluna e um índice a mais |
| Tipos fortes | `CompradorId` e `Sku`: construtor privado, só `de(String)` cria, e só quando o texto é válido; o domínio (`listas`, `Fracionamento`, `Rateio`) trabalha com eles e só volta a `String` na fronteira (lote para o mercado e `Pedido`) | Trocar comprador por SKU sem perceber; texto não validado chegando ao domínio | `TiposFortesTest` (formato, igualdade, ordem igual à do texto) | Conversão na fronteira, porque o contrato público é `String` |
| Consulta parametrizada | Todo SQL com `?`; busca exige id no formato RN-01 | Injeção de SQL | `RepositorioJdbcSegurancaTest` (nome `'; DELETE FROM pedido; --`, busca `x' OR '1'='1`) | Nenhum |
| Log seguro | `LogSeguro`: só `java.util.logging`, substitui controles, ` `, ` `, `\u0085`, caracteres de formato; recorta em 200; mensagens de rejeição sem o valor; da exceção do mercado só o nome da classe | Log injection, vazamento de dado sensível, log forjado | `LogSeguroTest`, `CotacaoTest.desqualificacao...UmaLinha`, `*.mensagemELogNaoRepetem...` | O log perde detalhe útil para depuração |
| Captura seletiva | Só `MercadoIndisponivelException` e `RuntimeException` do mercado; `Error` sempre propaga | Esconder falha da JVM como se fosse "mercado ruim" | `CotacaoTest.errorDaJvmNuncaEhCapturado`, `CompraFailoverTest.errorNaCompraPropaga...`, `EncerramentoRodadaTest.errorNoRepositorioPropaga` | Um `Error` aborta a rodada inteira |

## 5. Onde NÃO aplicamos defesa (e por quê)

1. **Dentro da barricada não se revalida.** `Fracionamento` e `Rateio` recebem `CompradorId` e `Sku`, que só existem se válidos, e confiam que a quantidade já foi checada. Revalidar duplicaria código e esconderia a responsabilidade da barricada.
2. **Não há timeout nas chamadas aos mercados.** Seria preciso rodar cada chamada em outra thread (`ExecutorService`), o que traz ciclo de vida, cancelamento e concorrência. Nenhuma regra exige; ficou como limitação.
3. **`Error` não é capturado**, nem para registrar em log. Logar um `OutOfMemoryError` pode falhar de novo; quem decide é a JVM ou quem chama.
4. **`Pedido` recebido em `salvar` não é revalidado** (só `requireNonNull`): ele só é criado por `Pedido.novo` ou `Pedido.restaurado`, ambos internos ao pacote.
5. **Asserções não substituem validação**: nenhuma entrada externa é checada com `assert`, porque em produção ele pode estar desligado.

## 6. Decisões difíceis e divergências do grupo

Não houve divergências entre integrantes porque o trabalho foi feito individualmente. As decisões abaixo foram as alternativas mais disputadas comigo mesmo, com o critério usado em cada uma.

1. **Busca com id inválido: lista vazia ou exceção?** A regra aceita as duas. Escolhemos lista vazia: a pergunta "quais pedidos esse id tem?" tem resposta segura ("nenhum"), não toca no banco e não registra a entrada como rejeição de lista.
2. **Chamar `frete()` quando os preços já desqualificaram o mercado?** Escolhemos não chamar. Cada chamada a um sistema hostil é risco e não muda o resultado. A ordem cotar, depois frete, continua garantida (`CotacaoTest.cotaPrecosAntesDoFrete`).
3. **Quantas vezes chamar `nome()`?** Uma vez por rodada. Um mercado que devolve nomes diferentes a cada chamada poderia vencer com um nome e aparecer com outro no pedido ou no desempate (`CotacaoTest.nomeConsultadoUmaVezPorMercado`).
4. **Colunas numéricas** usam `NUMERIC(1000, 2)` e textos usam `VARCHAR` sem limite curto, porque preços absurdos multiplicados por 999 estouravam `DECIMAL(19,2)` e nomes longos estouravam `VARCHAR(200)` (`nomesEValoresGrandesCabemNoBanco`).

## 7. Limitações conhecidas

* Mercado que trava (não responde) trava a rodada: não há timeout.
* `fecharRodada` segura o lock do sistema enquanto conversa com os mercados; `receberLista` concorrente espera.
* Com a conexão em autocommit desligado, `salvar` faz `commit`/`rollback` da transação inteira da conexão, inclusive de trabalho pendente do chamador. Savepoints resolveriam.
* Uma subclasse hostil de `BigDecimal` ainda pode mentir em `unscaledValue()`/`scale()` no momento da cópia; o que ela devolver ali é o que vale.
* Duas instâncias diferentes de mercado com o mesmo nome são tratadas como mercados distintos.

## 8. Quem fez o quê

| Integrante | Principais contribuições (commits, testes, partes do código) |
|---|---|
| Matheus Rodrigues | Todo o trabalho: caracterização, refatorações, TDD das 12 regras, blindagem e relatório |
