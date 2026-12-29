<p align="center">
  <img src="assets/banner.png" alt="Condomínio — Contas do condomínio em dia, luz da garagem sob controlo. Aplicação Android gratuita e de código aberto, com capturas de ecrã de demonstração." width="100%">
</p>

<p align="center">
  <img src="assets/badges/gratuito.svg" alt="100% gratuito">
  <img src="assets/badges/codigo-aberto.svg" alt="Código aberto · GPL-3.0">
  <img src="assets/badges/offline.svg" alt="Funciona offline">
  <img src="assets/badges/android.svg" alt="Android 8+">
  <img src="assets/badges/tablet.svg" alt="Telemóvel e tablet">
</p>

# Condomínio

**Contas do condomínio em dia, luz da garagem sob controlo.**

> «Feita para resolver problemas reais dos condomínios, com a ajuda de quem os vive todos os dias.»

O **Condomínio** é uma aplicação Android **gratuita e de código aberto** que ajuda a acompanhar os pagamentos ao condomínio e a eletricidade da garagem — de forma simples, organizada e sem folhas de cálculo perdidas.

Foi pensada para quem paga quotas todos os meses e quer saber, num relance, o que já está pago, o que falta pagar e quanto já gastou em extras. E foi também pensada para quem carrega o carro elétrico numa garagem partilhada e precisa de controlar os consumos e os pagamentos da luz.

Tudo funciona **offline**, **em português de Portugal** e **sem contas nem servidor**: os dados ficam guardados no telemóvel ou no tablet.

## Porquê o Condomínio?

- **Simples de usar.** Um painel claro mostra o ano, o total pago e a cobertura dos 12 meses. Um toque num mês mostra os pagamentos que o cobrem.
- **Feito para o dia a dia português.** Valores em euros, meses em português, formato de Excel e CSV compatível com o que já usas, e uma aplicação inteiramente em PT-PT.
- **Duas necessidades, uma aplicação.** Pagamentos do condomínio e luz da garagem vivem lado a lado, separados mas com a mesma lógica.
- **Sem surpresas.** Funciona sem Internet, não tem publicidade, não tem subscrições e não vende nem parte os teus dados.
- **Aberto a todos.** O código é público e licenciado sob GPL-3.0. Podes usá-lo, estudá-lo, modificá-lo e partilhá-lo.

## O que a aplicação é — e o que não é

| É | Não é |
| --- | --- |
| Um caderno de pagamentos pessoal e offline para uma fração e uma garagem | Um software de contabilidade certificado |
| Uma forma simples de consultar o histórico e os extras | Um sistema de gestão integral de condomínios |
| Uma aplicação Android para telemóvel e tablet | Uma plataforma multiutilizador com sincronização na nuvem |
| Uma ferramenta de registo manual e importação de folhas Excel | Um serviço de homebanking ou de conciliação bancária |
| Gratuita e de código aberto | Um produto com planos pagos ou funcionalidades bloqueadas |

Esta aplicação **não substitui** a contabilidade do condomínio nem a gestão de uma administração. É uma ferramenta pessoal de acompanhamento: não emite recibos ou faturas, não calcula quotas por fração, não gere vários condóminos e não cobra pagamentos. Ajuda-te a organizar a tua parte e a consultar o que já pagaste.

## Funcionalidades

### Disponíveis agora (versão 0.4)

**Início e cobertura anual**

- Painel por ano para **Condomínio** e **Luz garagem**, com total pago, número de pagamentos e barra de cobertura dos 12 meses.
- Estado de cada mês: pago, por pagar ou duplicado (com aviso de meses duplicados, que pode ser desligado).
- Meses futuros esmaecidos e meses com extras assinalados; tocar num mês mostra os pagamentos que o cobrem.
- Painel **Por pagar** com os valores pendentes e ação **Marcar pago** (a data de registo mantém-se).
- Em tablets e ecrãs largos, barra lateral de navegação e painel em duas colunas.

**Pagamentos**

- Lista por ano com pesquisa (mês, nota, valor, leitura) e filtros **Todos**, **Pago** e **Por pagar**.
- No filtro **Por pagar** do condomínio, os meses já fechados sem pagamento aparecem como **Sem pagamento registado**, prontos a registar.
- Formulário de novo pagamento ou edição: tipo, data, valor, estado **Pago/Por pagar**, meses cobertos (intervalos que atravessam o ano são suportados), extras individuais (descrição + valor), leitura do contador em kWh (na luz) e comprovativo em imagem ou PDF.
- Validação de valores nos formatos português e inglês e aviso antes de guardar meses já cobertos por outro pagamento.
- Detalhe do pagamento com meses cobertos, extras, leitura, comprovativo (abre numa aplicação externa) e botão de edição.

**Extras e Histórico**

- Registo de despesas extra ao detalhe (por exemplo, pintura das escadas, seguro do edifício, substituição de equipamento) com descrição e valor.
- Histórico por ano com total pago, extras e as 1–2 maiores despesas de extras de cada ano; tocar num ano abre os pagamentos respetivos.
- Totais gerais de pagamentos e de extras no final do Histórico.
- Nos registos antigos importados só com nota, os extras são estimados a partir da diferença entre o valor pago e a quota mensal normal do ano.

**Partilha de email ou PDF para a aplicação**

- Partilha um email ou um PDF do condomínio (por exemplo, um extrato) para o Condomínio e abre o formulário de pagamento já pré-preenchido.
- A aplicação lê o total em débito, o mês e as linhas da tabela que não sejam a quota normal, transformando-as em extras com nome e valor.
- O pagamento fica como **Por pagar** para confirmares os meses e guardares quando estiveres pronto.
- A leitura do PDF é feita no dispositivo; PDFs digitalizados sem texto selecionável não são reconhecidos.

**Luz da garagem e leituras do contador**

- Módulo próprio para a eletricidade da garagem, com o mesmo painel, lista e histórico de pagamentos.
- **Registar leitura**: fotografia ou imagem do contador, leitura em kWh, email e mensagem pronta a enviar.
- Leitura automática dos kWh a partir da fotografia do contador, com modelo incluído no APK e funcionamento offline. O valor é sempre editável e precisa de confirmação.
- Email com texto predefinido (cumprimento conforme a hora do dia, leitura, data e fotografia em anexo), aberto na aplicação de email do telemóvel; o endereço pode ser escolhido dos contactos, sem permissão de acesso à lista de contactos.
- Lista **Leituras do contador** com fotografia, estado (enviado/por enviar), reenvio e eliminação (com confirmação e remoção da fotografia).
- Exportação própria da luz para Excel, com folha **Resumo** e folhas anuais, reconhecida automaticamente na importação.

**Lembretes e segurança**

- Lembrete mensal sobre meses já fechados: distingue **"está por pagar"** (valor registado como Por pagar) de **"ainda não tem pagamento registado"**. Pode ser desligado nas Definições.
- Aviso de meses duplicados no painel, também configurável.
- Bloqueio opcional com biometria ou código do telemóvel; volta a pedir autenticação quando a aplicação regressa do segundo plano.

**Dados: importar, exportar e backup**

- **Importar do Excel**: lê diretamente ficheiros `.xlsx` do condomínio e da luz da garagem, sem bibliotecas externas de Excel.
- **Exportar CSV** para abrir no Excel, **Exportar para Excel** (pagamentos do condomínio) e **Exportar Luz p/ Excel** (reimportável).
- **Criar backup (ZIP)** com dados, comprovativos e fotografias das leituras; mostra a data do último backup.
- **Restaurar backup**: substitui os dados atuais após confirmação, com validação de segurança das entradas do ZIP.

**Interface**

- Aplicação em português de Portugal, com tema claro e escuro.
- Layout adaptativo para telemóveis, tablets e ecrãs em largura.
- Guia rápido em *Definições → Instruções de utilização*.

### Planeadas ou em estudo (ainda não implementadas)

> Nada nesta lista está implementado nem tem prazo prometido. São ideias e próximos passos, muitos deles dependentes da ajuda da comunidade.

- **Integração contínua** para correr os testes e verificar a compilação em cada contribuição.
- **Mais formatos de importação** de folhas de cálculo para além do layout original do Condomínio.
- **Redesenho do seletor de meses** e avaliação de uma fonte própria para a interface.
- **Suporte para várias frações ou vários condomínios** no mesmo dispositivo.
- **Sincronização entre dispositivos** (não existe; contrariaria o modelo offline por omissão e só faria sentido com uma decisão comunitária clara).
- **Versão para computador ou web** (não existe; a aplicação é apenas Android).

## Capturas de ecrã

Todas as imagens foram capturadas num **ambiente de demonstração separado**, com **dados exclusivamente fictícios** e coerentes entre ecrãs: *Condomínio das Oliveiras*, *Fração B · 3.º Dto.*, *Garagem 14*, contador com o número fictício `4408217` e email `energia@jardimdasoliveiras.example` (domínio reservado para exemplos). Nenhuma pessoa, condomínio, morada ou pagamento real está representado.

Clique numa imagem para a abrir em tamanho real.

<table>
  <tr>
    <td align="center" width="33%">
      <a href="assets/screenshots/01-inicio-condominio.png"><img src="assets/screenshots/01-inicio-condominio.png" width="240" alt="Ecrã de Início do Condomínio das Oliveiras com total pago em 2026, cobertura de 12/12 meses e meses com extras assinalados"></a><br>
      <b>Início</b><br><sub>Resumo do ano, cobertura dos 12 meses e meses com extras.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/04-pagamentos.png"><img src="assets/screenshots/04-pagamentos.png" width="240" alt="Lista de pagamentos de 2026 com um pagamento por pagar de janeiro de 2027 e quatro pagamentos já pagos"></a><br>
      <b>Pagamentos</b><br><sub>Pesquisa, filtros e estado de cada pagamento.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/07-historico.png"><img src="assets/screenshots/07-historico.png" width="240" alt="Histórico anual com totais pagos, extras e maiores despesas de extras por ano"></a><br>
      <b>Histórico</b><br><sub>Totais por ano, extras e total geral.</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="33%">
      <a href="assets/screenshots/03-luz-garagem.png"><img src="assets/screenshots/03-luz-garagem.png" width="240" alt="Painel da Luz garagem com total pago em 2026 e leituras do contador"></a><br>
      <b>Luz da garagem</b><br><sub>Pagamentos da eletricidade e leituras do contador.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/08-registar-leitura.png"><img src="assets/screenshots/08-registar-leitura.png" width="240" alt="Ecrã Registar leitura com fotografia fictícia do contador, leitura 48590 preenchida automaticamente e mensagem de email"></a><br>
      <b>Registar leitura</b><br><sub>Leitura automática dos kWh na fotografia do contador.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/09-leituras-contador.png"><img src="assets/screenshots/09-leituras-contador.png" width="240" alt="Lista de leituras do contador com fotografias fictícias, reenvio e eliminação"></a><br>
      <b>Leituras do contador</b><br><sub>Histórico de leituras, reenvio e eliminação.</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="33%">
      <a href="assets/screenshots/05-detalhe-pagamento.png"><img src="assets/screenshots/05-detalhe-pagamento.png" width="240" alt="Detalhe de um pagamento de 285,50 euros com extras e comprovativo em PDF"></a><br>
      <b>Detalhe do pagamento</b><br><sub>Meses cobertos, extras e comprovativo em PDF.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/06-formulario-pagamento.png"><img src="assets/screenshots/06-formulario-pagamento.png" width="240" alt="Formulário de edição de pagamento com valor, estado, meses cobertos, extra e comprovativo"></a><br>
      <b>Formulário de pagamento</b><br><sub>Estado, meses, extras individuais e comprovativo.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/12-partilha-email.png"><img src="assets/screenshots/12-partilha-email.png" width="240" alt="Formulário de novo pagamento preenchido a partir de um email partilhado, com valor 132,45 euros, estado por pagar e um extra"></a><br>
      <b>Partilha de email ou PDF</b><br><sub>Total, mês e extras lidos e prontos a confirmar.</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="33%">
      <a href="assets/screenshots/02-inicio-por-pagar.png"><img src="assets/screenshots/02-inicio-por-pagar.png" width="240" alt="Painel de Início com a cobertura completa e o cartão Por pagar de 132,45 euros"></a><br>
      <b>Início — Por pagar</b><br><sub>Valores pendentes com ação para marcar como pago.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/10-definicoes.png"><img src="assets/screenshots/10-definicoes.png" width="240" alt="Definições com nome do condomínio, fração, número de garagem e interruptores da luz, lembretes e segurança"></a><br>
      <b>Definições</b><br><sub>Dados do condomínio, luz da garagem e lembretes.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/11-definicoes-dados.png"><img src="assets/screenshots/11-definicoes-dados.png" width="240" alt="Secção de Dados das Definições com importação, exportações, backup e restauro"></a><br>
      <b>Definições — Dados</b><br><sub>Importar, exportar, criar e restaurar backup.</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="33%">
      <a href="assets/screenshots/13-modo-escuro.png"><img src="assets/screenshots/13-modo-escuro.png" width="240" alt="Painel de Início no modo escuro"></a><br>
      <b>Modo escuro</b><br><sub>O mesmo painel, com tema escuro.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/14-tablet-condominio.png"><img src="assets/screenshots/14-tablet-condominio.png" width="360" alt="Painel em tablet com barra lateral e duas colunas: cobertura dos meses e cartão Por pagar"></a><br>
      <b>Tablet — Condomínio</b><br><sub>Barra lateral e painel em duas colunas.</sub>
    </td>
    <td align="center" width="33%">
      <a href="assets/screenshots/15-tablet-luz.png"><img src="assets/screenshots/15-tablet-luz.png" width="360" alt="Painel da Luz garagem em tablet com cobertura e leituras do contador lado a lado"></a><br>
      <b>Tablet — Luz da garagem</b><br><sub>Cobertura e leituras lado a lado.</sub>
    </td>
  </tr>
</table>

## Instalação e utilização

### Requisitos

**Para utilizar a aplicação**

- Telemóvel ou tablet com **Android 8.0 ou superior** (API 26+).
- Para leituras automáticas do contador, uma fotografia nítida do mostrador (a leitura é sempre editável manualmente).
- Uma aplicação de email instalada, se quiseres enviar as leituras (a aplicação prepara o email; o envio é feito pela aplicação de email escolhida).

**Para compilar a partir do código**

- **Android Studio** com **JDK 17** e **Android SDK 35**; ou
- linha de comandos com JDK 17, `JAVA_HOME` e `ANDROID_HOME` configurados.
- O Gradle 8.9 é descarregado automaticamente pelo Gradle wrapper incluído no projeto.

### Descarregar a aplicação (APK)

Vai às [versões publicadas](https://github.com/morcegolas/condominio/releases), escolhe a versão mais recente e descarrega o ficheiro `.apk` (ex.: `condominio_v0.4.apk`). No telemóvel, abre o ficheiro e aceita a instalação de apps desconhecidas quando o sistema pedir. O APK é assinado com uma chave própria de release; as versões seguintes instalam por cima sem perder dados.

### Experimentar a partir do código

```bash
git clone https://github.com/morcegolas/condominio.git
cd condominio
```

1. Abre a pasta no Android Studio.
2. Deixa o Gradle sincronizar (descarrega as dependências e o Gradle 8.9).
3. Liga um telemóvel Android 8+ com a depuração USB ativa ou cria um emulador e corre a configuração **app**.

Pela linha de comandos:

```bash
# Compilar a versão de desenvolvimento
./gradlew assembleDebug

# Instalar num telemóvel ou emulador ligado
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Correr os testes unitários (62 testes na versão 0.4)
./gradlew testDebugUnitTest
```

No Windows, usa `gradlew.bat` em vez de `./gradlew`.

> **APK publicado:** a versão assinada está disponível nas [versões publicadas](https://github.com/morcegolas/condominio/releases). O APK de desenvolvimento é maior do que a versão final porque inclui o modelo de reconhecimento de texto e todas as arquiteturas.

### Configuração inicial

1. Abre a aplicação e, se pedido, permite as notificações (necessárias para os lembretes mensais).
2. Vai a **Definições** e preenche:
   - **Condomínio** — o nome que aparece no topo do Início;
   - **Fração** — por exemplo, `Fração B · 3.º Dto.`;
   - **Número de Garagem** — por exemplo, `14` (aparece como `Garagem 14` no painel da luz).
3. Define se queres mostrar a **Luz da garagem**. Desligar não apaga dados: apenas esconde o painel, as leituras, o campo da garagem e a exportação da luz.
4. Ativa ou desativa os **lembretes**, o **aviso de meses duplicados** e o **bloqueio por biometria**.
5. Se já tens uma folha Excel de pagamentos, usa **Definições → Importar do Excel**. Confirma a substituição: a importação substitui os dados do tipo correspondente (condomínio ou luz).
6. Cria um **backup ZIP** regularmente e guarda-o em local seguro.

### Exemplos de utilização

**Registar a quota do condomínio**

1. Em **Início**, escolhe **Condomínio** e o ano.
2. Toca em **Registar pagamento**.
3. Confirma a data, escreve o valor (por exemplo, `205,50`), mantém **Pago** ou desliga para **Por pagar**.
4. Em **Meses cobertos**, escolhe o mês inicial e final (por exemplo, Janeiro 2026 a Março 2026).
5. Guarda. Os meses ficam assinalados no painel e o total do ano é atualizado.

**Registar um extra, como uma obra**

1. No mesmo formulário, em **Extras (opcional)**, preenche **Descrição** e **Valor** (por exemplo, `Pintura das escadas (1/2)` e `80,00`).
2. No campo **Valor** indicas o total efetivamente pago (a quota mais os extras). A secção de extras detalha a parte que corresponde às despesas extra.
3. Usa **+ Adicionar extra** para acrescentar mais linhas e o ícone do caixote para remover.
4. O Histórico usa esses itens para mostrar os extras separados por ano; nos registos antigos sem itens, estima-os a partir da nota e da quota normal.

**Registar um valor que ainda não pagaste**

1. Na aplicação de email ou num PDF do condomínio, escolhe **Partilhar** e seleciona **Condomínio**.
2. A aplicação abre o formulário com o total, o mês e os extras detetados, no estado **Por pagar**.
3. Confirma os meses cobertos (um extrato pode abranger vários meses) e guarda.
4. Quando pagares, toca em **Marcar pago** no painel **Por pagar** do Início. A data de registo original mantém-se.

**Controlar a luz da garagem**

1. Em **Início**, escolhe **Luz garagem**.
2. Toca em **Registar leitura**, tira uma fotografia ao contador ou escolhe uma imagem.
3. A aplicação tenta ler os kWh e preenche o campo **kW atuais**; confirma ou corrige o valor.
4. Confirma o **Email** (pode ser escolhido dos contactos com o ícone de pessoa) e toca em **Enviar por email**. A aplicação de email abre com a mensagem e a fotografia prontas.
5. Para registar o pagamento da eletricidade, usa **Registar pagamento** com o tipo **Luz garagem** e, se quiseres, a leitura do contador em kWh.
6. Em **Leituras do contador → Ver todas**, podes reenviar uma leitura ou apagá-la.

**Importar a folha original do Excel**

- **Importar do Excel** lê diretamente o `.xlsx` (sem bibliotecas externas de Excel).
- Folhas anuais com o nome do ano (`2026`, `2027`, …): cada pagamento ocupa um bloco de 11 linhas a partir da linha 3 — data, valor, pago, mês inicial, mês final e notas.
- Folha **Histórico**: cada linha com data (coluna A) e valor (coluna C) gera um pagamento pago, com o mês da própria data (o histórico não guarda os meses cobertos).
- A folha da luz é reconhecida automaticamente: formato novo com o separador **Resumo** (uma linha por mês, com leitura, pago e custo) ou formato antigo com o separador **Datas**.
- A importação **substitui** apenas os dados do tipo correspondente (condomínio ou luz), após confirmação.
- Quando um intervalo atravessa o ano (por exemplo, Dez→Jan), o ano é inferido a partir da data do pagamento.
- O importador foi feito para o layout da folha original; folhas com outra estrutura podem não ser reconhecidas corretamente.

**Exportar e guardar cópias**

- **Exportar CSV**: ficheiro com `;` e BOM UTF-8, pronto a abrir no Excel português, com as colunas `Data;Valor;Pago;Tipo;Mês início;Mês fim;kWh;Nota`.
- **Exportar para Excel**: uma folha por ano, só com os pagamentos do condomínio.
- **Exportar Luz p/ Excel**: folha `Resumo` + folhas anuais, reimportável pela própria aplicação.
- **Criar backup (ZIP)**: `backup.json` + `attachments/` (comprovativos) + `readings/` (fotografias) + `README.txt`.
- **Restaurar backup**: substitui os dados atuais pelo conteúdo do backup após confirmação; aceita backups na versão 1 e 2 e rejeita entradas com caminhos suspeitos.

## Resolução de problemas

| Situação | O que fazer |
| --- | --- |
| **Não encontro uma aplicação de email** ao enviar uma leitura | Instala ou ativa uma aplicação de email no telemóvel. A leitura fica guardada como *por enviar* e pode ser reenviada mais tarde em **Leituras do contador**. |
| **Estou sem Internet** ao enviar a leitura | A aplicação avisa que o email fica na caixa de saída da aplicação de email e será enviado quando houver ligação. O registo local é guardado na mesma. |
| **O PDF partilhado não é reconhecido** | PDFs digitalizados (imagens sem texto selecionável) não têm texto para ler. Nesse caso, regista o pagamento à mão. |
| **A partilha não preencheu o valor ou o mês** | Confirma que partilhaste texto ou um PDF com o total em débito e o mês no formato habitual. O formulário abre na mesma; podes preencher os campos manualmente. |
| **A leitura automática do contador falhou** | A fotografia pode estar desfocada, torta ou com reflexos. Tenta outra fotografia com os dígitos bem visíveis ou escreve os kWh manualmente no campo **kW atuais**. |
| **Aparece o aviso de meses duplicados** | Já existe um pagamento pago que cobre um dos meses escolhidos. Confirma se é intencional antes de guardar; podes cancelar ou desligar o aviso nas Definições. |
| **O lembrete mensal não chegou** | As notificações podem ser atrasadas ou bloqueadas pelas otimizações de bateria do fabricante. Confirma que as notificações da aplicação estão permitidas e, se necessário, retira a aplicação das otimizações de bateria. |
| **A importação do Excel não trouxe os dados esperados** | Confirma que estás a usar o layout original (folhas anuais com blocos de 11 linhas e/ou folha Histórico; luz com folha Resumo ou Datas). A importação substitui os dados do tipo correspondente — faz backup antes. |
| **Apaguei ou perdi dados** | Restaura o último backup ZIP em **Definições → Restaurar backup**. Sem backup não é possível recuperar dados apagados; desinstalar a aplicação também remove os dados locais. |
| **A biometria não está disponível** | A aplicação usa a biometria ou o código/padrão do telemóvel. Se o dispositivo não tiver autenticação configurada, o bloqueio não é imposto. |
| **Quero voltar a ver a Luz da garagem** | Em **Definições → Luz da garagem**, liga **Mostrar Luz da garagem**. Os dados nunca foram apagados. |
| **O ecrã não mostra o botão Guardar** | Desliza o formulário para baixo; o teclado pode estar a tapar a parte final. |

## Privacidade e dados

A privacidade foi desenhada a partir do que a aplicação realmente faz:

- **Não existe servidor da aplicação, conta, publicidade, análises ou rastreio.** O manifesto não pede permissão de Internet.
- Os dados são guardados **apenas no dispositivo**: base de dados local Room/SQLite, preferências DataStore e ficheiros privados da aplicação.
- **Permissões pedidas:** notificações (Android 13+) para lembretes e estado da rede para indicar se há ligação ao preparar emails. A câmara, os ficheiros e os contactos são acedidos através dos seletores do sistema, sem permissões adicionais.
- **A leitura do contador e dos PDFs acontece no dispositivo.** O modelo de reconhecimento de texto vai incluído no APK e funciona offline.
- O bloqueio por biometria ou código protege o acesso à interface, mas **não encripta** a base de dados nem os ficheiros da aplicação.
- O **backup ZIP não é encriptado** e contém pagamentos, leituras, emails associados, comprovativos e fotografias. Guarda-o em local seguro.
- O Android pode incluir os dados da aplicação nas cópias de segurança do sistema, se essa opção estiver ativa no dispositivo. Podes desativar a cópia de segurança do sistema (ou do fabricante) nas definições do Android, se essa opção estiver disponível.
- O envio de emails é feito pela aplicação de email que escolheres; a aplicação Condomínio não envia emails diretamente.

Para mais detalhes, incluindo o modelo de segurança e como relatar uma vulnerabilidade, consulta [SECURITY.md](SECURITY.md).

## Licenciamento

Este projeto é **software livre e de código aberto**, distribuído sob a **GNU General Public License v3.0 (GPL-3.0)**. O texto completo está em [LICENSE](LICENSE).

Isto significa, em resumo:

- Podes **usar** a aplicação para qualquer fim, incluindo comercialmente, sem pagar nada.
- Podes **estudar** o código e **modificar** a aplicação.
- Podes **redistribuir** cópias e versões modificadas, desde que o faças também sob a GPL-3.0 e disponibilizes o código-fonte correspondente.
- O software é fornecido **sem garantias**, tal como descrito na licença.

Copyright © 2026 Morcegolas.

A aplicação usa bibliotecas de terceiros com licenças próprias (por exemplo, AndroidX e Kotlin sob Apache-2.0, PDFBox Android e Coil sob Apache-2.0, e ML Kit da Google sujeito aos termos da Google). Essas licenças mantêm-se aplicáveis aos respetivos componentes.

## Próximos passos e estado de desenvolvimento

**Estado atual:** versão **0.4** (29 de dezembro de 2026), funcional e estável para utilização pessoal. Não há funcionalidades a meio: tudo o que está descrito acima como disponível está implementado e coberto por 62 testes unitários.

**A seguir ao lançamento**

- Ativar as **Discussões** e os formulários de pedidos deste repositório.
- Adicionar **integração contínua** para correr os testes em cada contribuição.
- Criar um conjunto de **dados de demonstração** reutilizável para novas capturas e testes.

**Ideias em estudo (sem prazo e sem compromisso)**

- Apoio a várias frações ou condomínios no mesmo dispositivo.
- Importação de folhas com layouts diferentes do original.
- Mais opções de acessibilidade e de personalização visual.
- Melhorias nos lembretes e na explicação dos extras estimados.

As prioridades serão definidas em conjunto com a comunidade, através das Discussões e dos pedidos de funcionalidade. Se tens uma necessidade real, conta-nos: é assim que este projeto evolui.

## Comunidade

> «Feita para resolver problemas reais dos condomínios, com a ajuda de quem os vive todos os dias.»

O Condomínio é um projeto aberto a contribuições — de programadores e de quem nunca programou. Se vives num condomínio, carregas o carro elétrico numa garagem partilhada ou administras um edifício, a tua experiência é essencial para decidir o que vale a pena melhorar.

**Podes ajudar assim:**

- **Condóminos:** conta-nos como controlas os pagamentos e que informação te faz falta.
- **Utilizadores de garagens partilhadas e carregadores elétricos:** partilha como divides consumos e o que gostarias de ver registado.
- **Administradores de condomínio:** ajuda-nos a perceber extratos, emails e necessidades reais do dia a dia.
- **Programadores e designers:** revê o código, propõe melhorias, corrige erros ou ajuda na interface e na documentação.

**Onde participar:**

- [Discussões](https://github.com/morcegolas/condominio/discussions) — ideias, perguntas e experiências de utilização.
- [Pedidos de funcionalidade](https://github.com/morcegolas/condominio/issues/new?template=feature_request.yml) — propõe uma melhoria com o formulário simples.
- [Relatos de erro](https://github.com/morcegolas/condominio/issues/new?template=bug_report.yml) — ajuda-nos a corrigir problemas.
- [CONTRIBUTING.md](CONTRIBUTING.md) — guia completo para contribuir, com ou sem programação.
- [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) — regras de convivência da comunidade.
- [SECURITY.md](SECURITY.md) — como relatar uma falha de segurança em privado.

Ao participares, lembra-te: **usa sempre dados fictícios**. Nunca publiques dados reais de pessoas, condomínios, moradas, matrículas, contadores, extratos ou backups.

## Tecnologias e estrutura

**Tecnologias principais**

- **Kotlin 2.0.21** e **Jetpack Compose** (Material 3, Compose BOM 2024.12.01)
- **Android** mínimo 8.0 (API 26), compileSdk/targetSdk 35, JDK 17
- **Room 2.6.1** (base de dados com migrações 1→6), **DataStore Preferences 1.1.1**, **WorkManager 2.10.0**
- **Navigation Compose 2.8.5**, **Coil 2.7.0**, **Biometric 1.1.0**
- **PDFBox Android 2.0.27.0** para leitura local de PDFs
- **ML Kit Text Recognition 16.0.1** com modelo incluído para leitura offline do contador
- **Android Gradle Plugin 8.7.3**, **Gradle 8.9**
- **62 testes unitários JUnit** na versão 0.4

**Estrutura do projeto**

```
.
├── app/src/main/java/pt/condominio/app/
│   ├── MainActivity.kt, CondominioApp.kt
│   ├── data/            Room, importação/exportação Excel, backup, definições, OCR do contador
│   ├── domain/          meses, formatação, cobertura anual, extras, lembretes, leitor do contador, parser de partilha
│   ├── notifications/   lembretes mensais (WorkManager)
│   └── ui/              Compose: painel, lista, formulário, detalhe, histórico, definições, leituras
├── app/src/test/        62 testes unitários
├── assets/              imagem de apresentação, selos e capturas de ecrã com dados fictícios
├── .github/             modelos de pedidos, pedidos de integração e discussões
├── CONTRIBUTING.md, CODE_OF_CONDUCT.md, SECURITY.md, CHANGELOG.md, LICENSE
└── README.md
```

Modelo principal: `Payment(id, dateEpochDay, amountCents, paid, monthFrom, monthTo, note, attachmentPath, kind, kwh, extrasCents, extras)`, com os meses codificados como `AAAAMM`. A cobertura mensal e os avisos de duplicados são calculados em tempo de execução, não guardados. As leituras do contador ficam em `Reading(id, dateEpochDay, kwh, photoPath, email, message, sent)`.

---

<p align="center">
  <b>Feito para resolver problemas reais dos condomínios, com a ajuda de quem os vive todos os dias.</b><br>
  <sub>Projeto gratuito e de código aberto · Português de Portugal · <a href="LICENSE">GPL-3.0</a></sub>
</p>
