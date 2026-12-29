# Histórico de alterações

Todas as alterações relevantes da aplicação **Condomínio** são registadas neste ficheiro. O formato inspira-se em [Keep a Changelog](https://keepachangelog.com/pt-PT/1.1.0/) e o projeto segue versionamento semântico adaptado à fase 0.x.

## [0.4] — 29 de dezembro de 2026

Primeira versão preparada para publicação pública como projeto de código aberto. A versão interna é `0.4` (`versionCode 4`).

### Adicionado

- **Publicação pública**: repositório no GitHub e **APK assinado** (chave de release própria) disponível nas versões publicadas.
- **Dois módulos no mesmo dispositivo**: pagamentos do condomínio e luz da garagem, com seletor no Início, Pagamentos e Histórico.
- **Painel de cobertura dos 12 meses**: total pago, número de pagamentos, barra de progresso, estado de cada mês (pago, por pagar ou duplicado), meses com extras assinalados e resumo ao tocar num mês.
- **Pagamentos por pagar**: registo de valores recebidos mas ainda não pagos, com painel próprio no Início e ação "Marcar pago" sem alterar a data original.
- **Extras detalhados por pagamento**: lista de despesas com descrição e valor (por exemplo, obras, seguros ou desvios), usada nos totais e no Histórico.
- **Histórico anual**: totais pagos e extras por ano, com as 1–2 maiores despesas de extras de cada ano e total geral.
- **Registo de leituras da luz da garagem**: fotografia ou imagem do contador, leitura em kWh, email e mensagem pronta a enviar; lista de leituras com reenvio e eliminação.
- **Leitura automática do contador**: reconhecimento dos kWh na fotografia com modelo incluído no APK, offline, com campo editável e confirmação.
- **Partilha de email ou PDF para a aplicação**: extração do total, do mês e das linhas de extras de extratos discriminados, abrindo o formulário de pagamento pré-preenchido como "Por pagar".
- **Lembretes mensais**: aviso sobre meses já fechados que estão por pagar ou sem pagamento registado.
- **Bloqueio por biometria ou código**, com novo pedido ao abrir ou ao voltar ao segundo plano.
- **Importação e exportação**: importação do Excel do condomínio e da luz; exportação em CSV, Excel do condomínio e Excel da luz reimportável.
- **Backup e restauro em ZIP** com pagamentos, leituras, comprovativos e fotografias (formato de backup v2, compatível com v1).
- **Interface responsiva**: barra inferior em telemóvel, barra lateral e painel em duas colunas em tablets e ecrãs largos; tema claro e escuro.
- **Guia rápido** em *Definições → Instruções de utilização*.

### Alterado

- Valores monetários passam a aceitar formatos portugueses e ingleses (`1.234,56`, `1234,56`, `130.90`, `1.234`) e a rejeitar casos ambíguos.
- Meses futuros deixam de contar como "por pagar"; o mês corrente também não entra no total de meses em falta.
- Lembrete mensal focado apenas em meses já fechados, distinguindo "está por pagar" de "ainda não tem pagamento registado".
- Exportações CSV e Excel passam a correr fora do fio principal da interface.
- Comprovativos em PDF ou imagem abrem numa aplicação externa.
- O email da primeira leitura deixou de estar fixo no código e passa a ser guardado nas definições.
- Design renovado: tipografia e formas revistas, números tabulares, ícones em vez de emojis e estados vazios redesenhados.

### Corrigido

- Restauro de backups grandes em streaming, sem carregar todos os anexos em memória.
- Proteção contra *Zip Slip* no restauro e limpeza de ficheiros inválidos.
- Formulários e fotografias sobrevivem a rotação do ecrã e a mudanças de configuração.
- "Marcar pago" já não reescreve a data original do pagamento.
- Remoção do `fallbackToDestructiveMigration`: uma migração em falta deixa de apagar os dados silenciosamente.
- Anexos e fotografias órfãos são limpos no arranque.
- Corrigida a abertura de comprovativos PDF e o bloqueio biométrico ao regressar de ecrãs externos.

### Segurança

- Backups restaurados com validação de nomes de entradas e limpeza de ficheiros não referenciados.
- Sem permissão de Internet, sem contas e sem servidor; processamento de OCR e PDF feito localmente.
- 62 testes unitários verdes, incluindo ida-e-volta de backup, rejeição de caminhos maliciosos e importação/exportação.

## Versões anteriores (0.1 a 0.3)

Versões iniciais de desenvolvimento, não publicadas oficialmente. A versão 0.3 serviu de base à revisão técnica e ao redesenho que deram origem à 0.4.
