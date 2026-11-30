# InvestTrack — Diagramas UML

Feitos em **Mermaid** (uma das ferramentas indicadas na Aula 08). O GitHub desenha os blocos
abaixo direto nesta página. Os arquivos `.mmd` têm o código de cada diagrama e os `.png` são as
imagens para os slides.

> **Regra da dupla:** mudou o nome de uma classe, atributo ou método no código? Mude aqui também.
> O professor avalia se os diagramas estão **coerentes com o código** (2,0 pontos).

## Como ler (notação da Aula 08)

| No diagrama | Significado |
|---|---|
| `- nome: Tipo` / `+ metodo(p: Tipo): Retorno` | `-` privado, `+` público, `#` protegido; em UML o tipo vem **depois** |
| texto <u>sublinhado</u> | membro `static` |
| texto *em itálico* | método `abstract` |
| linha contínua com triângulo vazado | **herança** (`extends`) |
| linha tracejada com triângulo vazado | **implementação** (`implements`) |
| linha contínua com seta | **associação**: a classe guarda a outra num atributo |
| linha tracejada com seta | **relação momentânea**: a outra classe só aparece como parâmetro, variável local ou retorno |
| losango vazado | **agregação**: a parte é criada fora e chega por parâmetro |
| losango cheio | **composição**: o próprio todo faz o `new` da parte |
| `1`, `0..1`, `*` | multiplicidade |

Getters e setters simples foram omitidos, como recomenda a Aula 08 ("poluem sem informar").

## 1. Diagrama de Classes — parte 1: domínio da carteira

Hierarquia dos ativos, tributação, criação (Factory), armazenamento (Singleton) e serviços.

```mermaid
classDiagram
    direction TB

    namespace model {
        class AtivoFinanceiro {
            <<abstract>>
            - ticker: String
            - nome: String
            - quantidade: double
            - precoMedio: double
            - cotacaoAtual: double
            + AtivoFinanceiro(ticker: String, nome: String, quantidade: double, precoMedio: double)
            + atualizarCotacao(novaCotacao: double) void
            + comprar(quantidade: double, preco: double) void
            + vender(quantidade: double) void
            + calcularValorAtual() double
            + calcularLucroPrejuizo() double
            + calcularRendimentoProjetado(meses: int)* double
            + avaliarCenario(variacaoPct: double)* String
        }
        class Acao {
            - dividendYieldAnual: double
            + Acao(ticker: String, nome: String, quantidade: double, precoMedio: double, dividendYieldAnual: double)
            + calcularRendimentoProjetado(meses: int) double
            + avaliarCenario(variacaoPct: double) String
            + calcularImposto() double
        }
        class Criptomoeda {
            + Criptomoeda(ticker: String, nome: String, quantidade: double, precoMedio: double)
            + calcularRendimentoProjetado(meses: int) double
            + avaliarCenario(variacaoPct: double) String
            + calcularImposto() double
        }
        class RendaFixa {
            - taxaAnual: double
            - dataAplicacao: LocalDate
            - dataVencimento: LocalDate
            + RendaFixa(nome: String, valor: double, taxaAnual: double, dataVencimento: LocalDate)
            + investir(valor: double) void
            + resgatar(valor: double) void
            + calcularAliquotaIR() double
            + isAntesDoVencimento() boolean
            + calcularRendimentoProjetado(meses: int) double
            + avaliarCenario(variacaoPct: double) String
            + calcularImposto() double
        }
        class TipoAtivo {
            <<enumeration>>
            ACAO
            CRIPTOMOEDA
            RENDA_FIXA
        }
    }

    namespace interfaces {
        class Tributavel {
            <<interface>>
            + calcularImposto() double
        }
    }

    namespace factory {
        class AtivoFactory {
            + criarRendaFixa(nome: String, valor: double, taxaAnual: double, vencimento: LocalDate)$ RendaFixa
            + criarAtivo(tipo: TipoAtivo, ticker: String, nome: String, qtd: double, preco: double)$ AtivoFinanceiro
            - validarTicker(tipo: TipoAtivo, ticker: String)$ void
        }
    }

    namespace repository {
        class CarteiraRepository {
            <<Singleton>>
            - instancia: CarteiraRepository$
            - ativos: ConcurrentHashMap~String, AtivoFinanceiro~
            - CarteiraRepository()
            + getInstancia()$ CarteiraRepository
            + salvar(ativo: AtivoFinanceiro) void
            + buscar(ticker: String) AtivoFinanceiro
            + remover(ticker: String) void
            + listarTodos() List~AtivoFinanceiro~
            + listarTickersMonitorados() Set~String~
            + listarTributaveis() List~Tributavel~
        }
    }

    namespace service {
        class CarteiraService {
            - repositorio: CarteiraRepository
            + CarteiraService(repositorio: CarteiraRepository)
            + comprar(tipo: TipoAtivo, ticker: String, nome: String, qtd: double, preco: double) void
            + vender(ticker: String, qtd: double) void
            + investirRendaFixa(nome: String, valor: double, taxaAnual: double, vencimento: LocalDate) void
            + resgatarRendaFixa(nome: String, valor: double) String
            + calcularPatrimonioTotal() double
            + calcularLucroPrejuizoTotal() double
        }
        class CalculadoraIRService {
            + calcularImpostoTotal(itens: List~Tributavel~) double
            + gerarRelatorio(itens: List~Tributavel~) String
        }
    }

    namespace exception {
        class TickerInvalidoException
        class SaldoInsuficienteException
        class AtivoNaoEncontradoException
        class CotacaoIndisponivelException
    }

    class Exception {
        <<Java>>
    }

    %% heranca: linha continua com triangulo vazado
    AtivoFinanceiro <|-- Acao
    AtivoFinanceiro <|-- Criptomoeda
    AtivoFinanceiro <|-- RendaFixa
    Exception <|-- TickerInvalidoException
    Exception <|-- SaldoInsuficienteException
    Exception <|-- AtivoNaoEncontradoException
    Exception <|-- CotacaoIndisponivelException

    %% implementacao: linha tracejada com triangulo vazado
    Tributavel <|.. Acao
    Tributavel <|.. Criptomoeda
    Tributavel <|.. RendaFixa

    %% agregacao: os ativos sao criados fora (AtivoFactory) e entram por salvar(ativo)
    CarteiraRepository "0..1" o-- "*" AtivoFinanceiro : ativos

    %% associacao: atributo recebido no construtor
    CarteiraService --> "1" CarteiraRepository : repositorio

    %% relacoes momentaneas (parametro, variavel local ou retorno): linha tracejada
    CarteiraService ..> AtivoFactory : pede a criação
    AtivoFactory ..> AtivoFinanceiro : cria e devolve
    AtivoFactory ..> TipoAtivo
    AtivoFactory ..> TickerInvalidoException : lança
    AtivoFinanceiro ..> SaldoInsuficienteException : lança em vender()
    CarteiraService ..> AtivoNaoEncontradoException : lança
    CalculadoraIRService ..> Tributavel : percorre a lista
```

## 2. Diagrama de Classes — parte 2: monitoramento e interface

O diagrama abaixo descreve a implementação atual. O monitor escolhe o provedor pela opção de inicialização; não há alternância de provedor na tela nem Observer, alertas ou gráficos.

```mermaid
classDiagram
    direction TB

    namespace interfaces {
        class ProvedorCotacao {
            <<interface>>
            + buscarCotacaoAtual(ticker: String) double
        }
    }

    namespace api {
        class ProvedorApiReal {
            - URL_BINANCE: String$
            - URL_BRAPI: String$
            - CACHE_ACAO_MILLIS: long$
            - RETENTATIVA_ACAO_MILLIS: long$
            - cliente: HttpClient
            - cacheAcoes: Map~String, CotacaoArmazenada~
            - falhasAcoes: Map~String, FalhaArmazenada~
            + ProvedorApiReal()
            + buscarCotacaoAtual(ticker: String) double
            - buscarNaBinance(ticker: String) double
            - buscarNaBrapi(ticker: String) double
            - registrarFalha(ticker: String, anterior: CotacaoArmazenada, mensagem: String) double
            + extrairPrecoBinance(json: String)$ double
            + extrairPrecoBrapi(json: String)$ double
        }
        class CotacaoArmazenada {
            - preco: double
            - instante: long
        }
        class FalhaArmazenada {
            - instante: long
            - mensagem: String
        }
        class ProvedorSimulado {
            - VARIACAO_MAXIMA: double$
            - repositorio: CarteiraRepository
            - aleatorio: Random
            + ProvedorSimulado(repositorio: CarteiraRepository, semente: long)
            + buscarCotacaoAtual(ticker: String) double
        }
    }

    namespace service {
        class MonitorMercadoService {
            - INTERVALO_SEGUNDOS: int$
            - repositorio: CarteiraRepository
            - provedor: ProvedorCotacao
            - agendador: ScheduledExecutorService
            + MonitorMercadoService(provedor: ProvedorCotacao, repositorio: CarteiraRepository)
            + setProvedor(provedor: ProvedorCotacao) void
            + iniciar() void
            + parar() void
            + isRodando() boolean
            + executarCiclo() void
        }
        class CarteiraService
    }

    namespace model {
        class AtivoFinanceiro {
            <<abstract>>
            + atualizarCotacao(novaCotacao: double) void
        }
        class RendaFixa
    }

    namespace repository {
        class CarteiraRepository {
            <<Singleton>>
            + listarTickersMonitorados() Set~String~
            + listarTodos() List~AtivoFinanceiro~
            + buscar(ticker: String) AtivoFinanceiro
        }
    }

    namespace ui {
        class DashboardFrame {
            - service: CarteiraService
            - repositorio: CarteiraRepository
            - modelo: CarteiraTableModel
            - tabela: JTable
            - vender: JButton
            - patrimonio: JLabel
            - lucro: JLabel
            - status: JLabel
            + DashboardFrame(service: CarteiraService, repositorio: CarteiraRepository)
            - comprarAtivo() void
            - investirRendaFixa() void
            - venderSelecionado() void
            - resgatarRendaFixa(rendaFixa: RendaFixa) void
            - atualizarCarteira() void
        }
        class CarteiraTableModel {
            - COLUNAS: String[]$
            - ativos: List~AtivoFinanceiro~
            + atualizar(ativos: List~AtivoFinanceiro~) void
            + getAtivoAt(linha: int) AtivoFinanceiro
            + getRowCount() int
            + getColumnCount() int
            + getValueAt(linha: int, coluna: int) Object
        }
        class InvestTrackApp {
            + main(args: String[])$ void
            - escolherProvedor(args: String[], repositorio: CarteiraRepository)$ ProvedorCotacao
        }
    }

    namespace exception {
        class CotacaoIndisponivelException
    }

    class HttpClient {
        <<Java HTTP>>
    }
    class ScheduledExecutorService {
        <<Java concurrency>>
    }
    class JFrame {
        <<Swing>>
    }
    class AbstractTableModel {
        <<Swing>>
    }
    class JTable {
        <<Swing>>
    }

    ProvedorCotacao <|.. ProvedorApiReal
    ProvedorCotacao <|.. ProvedorSimulado
    JFrame <|-- DashboardFrame
    AbstractTableModel <|-- CarteiraTableModel
    MonitorMercadoService --> "1" ProvedorCotacao : provedor
    MonitorMercadoService --> "1" CarteiraRepository : repositorio
    ProvedorSimulado --> "1" CarteiraRepository : repositorio
    ProvedorApiReal --> "1" HttpClient : cliente
    ProvedorApiReal "1" *-- "*" CotacaoArmazenada : cacheAcoes
    ProvedorApiReal "1" *-- "*" FalhaArmazenada : falhasAcoes
    DashboardFrame --> "1" CarteiraService : service
    DashboardFrame --> "1" CarteiraRepository : repositorio
    DashboardFrame "1" *-- "1" CarteiraTableModel : modelo
    DashboardFrame --> "1" JTable : tabela
    CarteiraTableModel "*" o-- "*" AtivoFinanceiro : ativos
    InvestTrackApp ..> DashboardFrame : cria e exibe
    InvestTrackApp ..> MonitorMercadoService : cria, inicia e para
    InvestTrackApp ..> ProvedorCotacao : escolhe modo
    ProvedorApiReal ..> CotacaoIndisponivelException : lança
    MonitorMercadoService ..> AtivoFinanceiro : atualiza cotação
```

## 3. Diagrama de Sequência — monitoramento de cotações

O monitor percorre os ativos negociáveis imediatamente ao iniciar e a cada 15 segundos. A janela usa seu próprio Timer para atualizar a tabela e os totais a cada 2 segundos.

```mermaid
sequenceDiagram
    autonumber
    participant AG as Agendador<br/>ScheduledExecutorService
    participant MON as MonitorMercadoService
    participant REP as CarteiraRepository
    participant PROV as ProvedorCotacao
    participant BIN as Binance
    participant BR as brapi
    participant AT as AtivoFinanceiro
    participant TMR as Timer Swing
    participant DASH as DashboardFrame
    participant MOD as CarteiraTableModel

    Note over AG,MON: primeiro ciclo imediato; depois, intervalo de 15 segundos
    loop a cada 15 segundos
        AG->>MON: executarCiclo()
        MON->>REP: listarTickersMonitorados()
        REP-->>MON: tickers negociáveis (sem renda fixa)
        loop para cada ticker
            MON->>PROV: buscarCotacaoAtual(ticker)
            alt modo real e ticker termina em BRL
                PROV->>BIN: GET /api/v3/ticker/price
                BIN-->>PROV: JSON com preço
                PROV->>PROV: extrairPrecoBinance()
            else modo real e ticker de ação
                alt cotação em cache por menos de 30 min
                    PROV->>PROV: devolver preço armazenado
                else cache vencido
                    PROV->>BR: GET /api/v2/stocks/quote?symbols=ticker
                    BR-->>PROV: JSON com regularMarketPrice
                    PROV->>PROV: extrairPrecoBrapi() e guardar por 30 min
                end
            else modo simulado
                PROV->>PROV: variar cotação em até 2%
            end
            alt consulta concluída
                PROV-->>MON: cotação atual
                MON->>REP: buscar(ticker)
                REP-->>MON: ativo ou null
                opt ativo ainda existe na carteira
                    MON->>AT: atualizarCotacao(cotação)
                end
            else erro de cotação
                PROV-->>MON: CotacaoIndisponivelException
                MON->>MON: registra aviso e segue para o próximo ticker
            end
        end
    end

    Note over TMR,DASH: a atualização visual ocorre separada do monitor
    loop a cada 2 segundos
        TMR->>DASH: atualizarCarteira()
        DASH->>REP: listarTodos()
        REP-->>DASH: ativos atuais
        DASH->>MOD: atualizar(ativos)
        MOD-->>DASH: linhas da tabela
        DASH->>DASH: recalcular patrimônio e lucro/prejuízo
    end
```

## Padrões presentes no código atual

| Padrão | Classes | Aplicação |
|---|---|---|
| Singleton | `CarteiraRepository` | Mantém uma instância da carteira acessível pela interface e pelo monitor. |
| Factory Method | `AtivoFactory` | Cria ações, criptomoedas e renda fixa com validação centralizada. |
| Strategy | `ProvedorCotacao`, `ProvedorApiReal`, `ProvedorSimulado` | Permite selecionar a fonte no início: real por padrão ou simulada com `--simulado`. |

## Decisões da implementação

- O monitor executa o primeiro ciclo ao iniciar e depois consulta os ativos negociáveis a cada 15 segundos, em uma thread separada da interface.
- `ProvedorApiReal` consulta a Binance para pares de criptomoedas em BRL e a brapi para ações. A brapi é usada para PETR4, VALE3, ITUB4 e MGLU3; no plano gratuito, esses dados podem ter cerca de 30 minutos de atraso. As cotações de ações ficam em cache pelo mesmo período.
- `ProvedorSimulado` parte da cotação atual da carteira e aplica uma variação aleatória de até 2% por ciclo.
- O monitor busca o ativo novamente antes de atualizá-lo, pois ele pode ter sido vendido durante a consulta. Uma falha por ticker é tratada sem cancelar os ciclos seguintes.
- A tela atualiza a tabela, o patrimônio e o lucro ou prejuízo a cada 2 segundos. Aplicação e resgate de renda fixa passam pelo `CarteiraService`; renda fixa não recebe cotações de mercado do monitor.
- `InvestTrackApp` escolhe o modo simulado pelo argumento `--simulado`; sem esse argumento, usa os provedores reais. Ao fechar a janela, encerra o monitor.

## Organização do código

```
src/br/ufrn/imd/investtrack/
  model/  interfaces/  factory/  repository/  service/  api/  ui/  exception/
  ui/InvestTrackApp.java   ponto de entrada (main)
test/br/ufrn/imd/investtrack/   testes unitários (mesmos pacotes do src)
lib/                       junit-platform-console-standalone.jar
out/                       classes compiladas (no .gitignore)
```
