# InvestTrack

Aplicação Java Swing para registrar uma carteira de ações, criptomoedas e investimentos de renda fixa. A tela acompanha patrimônio e lucro ou prejuízo, permite registrar operações e atualiza cotações periodicamente.

## Requisitos

- JDK 25
- Windows PowerShell para os comandos abaixo
- Conexão com a internet para o modo de cotações reais

## Compilar

Abra o PowerShell na pasta do projeto e execute:

```powershell
$fontes = Get-ChildItem .\src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force .\out | Out-Null
javac -encoding UTF-8 -d .\out $fontes
```

## Executar

### Modo simulado

Não precisa de internet. As cotações dos ativos negociáveis variam em até 2% por ciclo de monitoramento.

```powershell
java -cp .\out br.ufrn.imd.investtrack.ui.InvestTrackApp --simulado
```

### Modo com cotações reais

Sem o argumento `--simulado`, a aplicação consulta a Binance para criptomoedas e a brapi para as ações disponíveis na tela:

```powershell
java -cp .\out br.ufrn.imd.investtrack.ui.InvestTrackApp
```

As cotações de PETR4, VALE3, ITUB4 e MGLU3 podem ser consultadas na brapi sem chave. No plano gratuito, os dados de ações têm atraso aproximado de 30 minutos; por isso, o programa mantém cada preço em cache por esse período. O monitor continua verificando a carteira a cada 15 segundos, mas essas verificações não tornam mais recente uma cotação atrasada. As criptomoedas são consultadas na Binance a cada ciclo.

## Usar a interface

- **Comprar ativo:** escolha ação ou criptomoeda e digite nome, ticker, quantidade e preço de compra. Tickers inválidos mostram as exceções de validação implementadas.
- **Investir em renda fixa:** informe nome da aplicação, valor, taxa anual em percentual e vencimento no formato `DD/MM/AAAA`.
- **Simular cenários de renda fixa:** no modo `--simulado`, selecione uma aplicação e escolha **Simular rendimento**. Informe prazo em meses e uma taxa anual hipotética; o cálculo aparece na hora e não altera a carteira nem a taxa cadastrada.
- **Avaliar cenário:** no modo `--simulado`, informe uma variação percentual para receber a análise didática do tipo de ativo. No modo normal, a tela compara a cotação disponível de ações e criptomoedas com o preço médio de compra e usa a variação calculada na análise. A avaliação não altera a cotação nem a posição e não é uma recomendação de investimento.
- **Vender ou resgatar:** selecione uma linha da carteira. Para renda fixa, o botão muda para **Resgatar**; informe o valor em reais. Um resgate antes do vencimento informa a estimativa de alíquota de IR do modelo.
- O patrimônio e o lucro ou prejuízo exibidos são recalculados pela carteira; a tabela atualiza a visualização a cada 2 segundos.

## Compilar e executar os testes

Depois de compilar o projeto principal, compile as classes de teste e execute o JUnit Platform Console, incluído em `lib`:

```powershell
$testes = Get-ChildItem .\test -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp ".\out;.\lib\junit-platform-console-standalone.jar" -d .\out $testes
java -jar .\lib\junit-platform-console-standalone.jar execute --class-path .\out --scan-class-path
```

## Observações

- Os valores registrados no programa são para controle e demonstração; a aplicação não envia ordens de compra ou venda a uma corretora.
- O modo simulado usa variações aleatórias para demonstração e não representa preços reais.
- A cotação de ações da brapi no plano gratuito é atrasada e não deve ser interpretada como cotação em tempo real.
- A renda fixa permite registrar aplicação e resgate; o modelo também oferece uma projeção de rendimento, que é diferente de uma cotação de mercado ao vivo.

## Padrões de projeto e justificativas

- **Factory (AtivoFactory):** centraliza os pontos de criação de ações, criptomoedas e renda fixa. Na criação de ações e criptomoedas, também valida ticker, quantidade e preço inicial. Assim, o CarteiraService pode coordenar as operações sem espalhar a lógica de criação dos ativos.
- **Singleton (CarteiraRepository):** mantém uma única instância do repositório em memória durante a execução. A interface e o monitoramento usam a mesma carteira, evitando cópias divergentes dos ativos.
- **Strategy (ProvedorCotacao):** define um contrato comum para buscar cotações. ProvedorApiReal e ProvedorSimulado implementam esse contrato, permitindo ao MonitorMercadoService usar a fonte real ou simulada sem depender dos detalhes de cada provedor. O modo é escolhido na inicialização; --simulado ativa o provedor de demonstração.
