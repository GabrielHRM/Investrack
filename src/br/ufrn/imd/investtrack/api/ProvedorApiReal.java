package br.ufrn.imd.investtrack.api;

import br.ufrn.imd.investtrack.exception.CotacaoIndisponivelException;
import br.ufrn.imd.investtrack.interfaces.ProvedorCotacao;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 Busca cotações de criptomoedas na Binance e ações brasileiras na brapi.
 As cotações gratuitas da brapi podem ter atraso de cerca de 30 minutos;
 por isso, cada preço de ação fica em cache por esse mesmo período.
*/
public class ProvedorApiReal implements ProvedorCotacao {
    private static final String URL_BINANCE = "https://api.binance.com/api/v3/ticker/price?symbol=";
    private static final String URL_BRAPI = "https://brapi.dev/api/v2/stocks/quote?symbols=";
    private static final long CACHE_ACAO_MILLIS = Duration.ofMinutes(30).toMillis();
    private static final long RETENTATIVA_ACAO_MILLIS = Duration.ofMinutes(5).toMillis();
    // A Binance responde assim: {"symbol":"BTCBRL","price":"612345.67000000"}
    private static final Pattern PRECO_BINANCE = Pattern.compile("\"price\"\\s*:\\s*\"([0-9.]+)\"");
    // A brapi retorna o preço dentro de results[0].data.regularMarketPrice.
    private static final Pattern PRECO_BRAPI = Pattern.compile("\"regularMarketPrice\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)");

    private final HttpClient cliente;
    private final Map<String, CotacaoArmazenada> cacheAcoes = new HashMap<>();
    private final Map<String, FalhaArmazenada> falhasAcoes = new HashMap<>();

    public ProvedorApiReal() {
        this.cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public double buscarCotacaoAtual(String ticker) throws CotacaoIndisponivelException {
        if (ticker.endsWith("BRL")) {
            return buscarNaBinance(ticker);
        }
        if (ticker.matches("[A-Z]{4}[0-9]{1,2}")) {
            return buscarNaBrapi(ticker);
        }
        throw new CotacaoIndisponivelException("Cotação de " + ticker + " ainda não é buscada na internet.");
    }

    private double buscarNaBinance(String ticker) throws CotacaoIndisponivelException {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(URL_BINANCE + ticker))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        try {
            HttpResponse<String> resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                throw new CotacaoIndisponivelException(
                        "Binance respondeu HTTP " + resposta.statusCode() + " para " + ticker + ".");
            }
            return extrairPrecoBinance(resposta.body());
        } catch (IOException erro) {
            throw new CotacaoIndisponivelException("Sem conexão com a Binance: " + erro.getMessage());
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new CotacaoIndisponivelException("Consulta à Binance interrompida.");
        }
    }

    /* Busca uma ação e reaproveita a cotação por 30 minutos, respeitando a atualização do plano gratuito. */
    private synchronized double buscarNaBrapi(String ticker) throws CotacaoIndisponivelException {
        long agora = System.currentTimeMillis();
        CotacaoArmazenada anterior = cacheAcoes.get(ticker);
        if (anterior != null && agora - anterior.instante < CACHE_ACAO_MILLIS) {
            return anterior.preco;
        }

        FalhaArmazenada falhaAnterior = falhasAcoes.get(ticker);
        if (falhaAnterior != null && agora - falhaAnterior.instante < RETENTATIVA_ACAO_MILLIS) {
            if (anterior != null) {
                return anterior.preco;
            }
            throw new CotacaoIndisponivelException(falhaAnterior.mensagem);
        }

        URI uri = URI.create(URL_BRAPI + URLEncoder.encode(ticker, StandardCharsets.UTF_8));
        HttpRequest pedido = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                return registrarFalha(ticker, anterior,
                        "brapi respondeu HTTP " + resposta.statusCode() + " para " + ticker + ".");
            }
            double preco = extrairPrecoBrapi(resposta.body());
            cacheAcoes.put(ticker, new CotacaoArmazenada(preco, agora));
            falhasAcoes.remove(ticker);
            return preco;
        } catch (IOException erro) {
            return registrarFalha(ticker, anterior, "Sem conexão com a brapi: " + erro.getMessage());
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new CotacaoIndisponivelException("Consulta à brapi interrompida.");
        } catch (CotacaoIndisponivelException erro) {
            return registrarFalha(ticker, anterior, erro.getMessage());
        }
    }

    /* Guarda o erro por alguns minutos e mantém a última cotação válida se houver. */
    private double registrarFalha(String ticker, CotacaoArmazenada anterior, String mensagem)
            throws CotacaoIndisponivelException {
        falhasAcoes.put(ticker, new FalhaArmazenada(System.currentTimeMillis(), mensagem));
        if (anterior != null) {
            return anterior.preco;
        }
        throw new CotacaoIndisponivelException(mensagem);
    }

    // Separa a leitura da resposta HTTP para validar formatos sem depender da internet.
    static double extrairPrecoBinance(String json) throws CotacaoIndisponivelException {
        Matcher matcher = PRECO_BINANCE.matcher(json);
        if (!matcher.find()) {
            throw new CotacaoIndisponivelException("Resposta da Binance sem preço: " + json);
        }
        double preco = converterPreco(matcher.group(1), "Binance");
        return preco;
    }

    // Lê o preço de mercado retornado pela brapi para uma única ação.
    static double extrairPrecoBrapi(String json) throws CotacaoIndisponivelException {
        Matcher matcher = PRECO_BRAPI.matcher(json);
        if (!matcher.find()) {
            throw new CotacaoIndisponivelException("Resposta da brapi sem preço de ação.");
        }
        return converterPreco(matcher.group(1), "brapi");
    }

    private static double converterPreco(String texto, String provedor) throws CotacaoIndisponivelException {
        double preco;
        try {
            preco = Double.parseDouble(texto);
        } catch (NumberFormatException erro) {
            throw new CotacaoIndisponivelException(provedor + " devolveu um preço malformado: " + texto);
        }
        if (!Double.isFinite(preco) || preco <= 0.0) {
            throw new CotacaoIndisponivelException(provedor + " devolveu um preço inválido: " + preco);
        }
        return preco;
    }

    private static final class CotacaoArmazenada {
        private final double preco;
        private final long instante;

        private CotacaoArmazenada(double preco, long instante) {
            this.preco = preco;
            this.instante = instante;
        }
    }

    private static final class FalhaArmazenada {
        private final long instante;
        private final String mensagem;

        private FalhaArmazenada(long instante, String mensagem) {
            this.instante = instante;
            this.mensagem = mensagem;
        }
    }
}
