# Política de Segurança

A segurança e a privacidade dos dados de quem usa o **Condomínio** são importantes. Obrigado por ajudares a manter a aplicação segura.

## Versões suportadas

| Versão | Suporte de segurança |
| --- | --- |
| 0.4 | Sim |
| Anterior a 0.4 | Não |

A versão 0.4 é a primeira versão preparada para publicação pública. Enquanto o projeto estiver em fase 0.x, as correções de segurança são aplicadas na versão mais recente.

## Como comunicar uma vulnerabilidade

**Não abras um pedido público para vulnerabilidades de segurança**, nem publiques detalhes antes de existir uma correção.

1. Se a opção **Relatar uma vulnerabilidade** estiver ativa no GitHub, usa o separador **Security** do repositório (`https://github.com/morcegolas/condominio/security`) para enviar um relato privado.
2. Se essa opção não estiver disponível, contacta o mantenedor em privado através do perfil [@morcegolas](https://github.com/morcegolas), explicando que se trata de um relato de segurança.
3. Inclui, se possível:
   - versão da aplicação (visível em *Definições → Sobre*), versão do Android e modelo do dispositivo;
   - descrição do problema e do impacto;
   - passos para reproduzir ou uma prova de conceito;
   - sugestão de correção, se a tiveres.

**Não utilizes dados reais nos relatos.** Usa dados fictícios, um backup de demonstração ou um dispositivo de testes. Nunca envies backups reais, extratos, fotografias de contadores, emails ou dados de terceiros.

## O que podes esperar

- Confirmação de receção, tanto quanto possível, num prazo razoável.
- Uma avaliação inicial e, se aplicável, um plano de correção.
- Crédito pelo relato, se assim o desejares, após a correção ser publicada.
- Este é um projeto voluntário e não comercial: não há prazos contratuais nem recompensas financeiras. Fazemos o possível para responder com brevidade.

Pedimos que dês um prazo razoável para a correção antes de divulgares publicamente o problema.

## Âmbito

Estão no âmbito desta política vulnerabilidades no código da aplicação, por exemplo:

- fuga de dados para fora do dispositivo ou comportamento inesperado de rede;
- falhas no bloqueio por biometria/código que permitam aceder aos dados sem autenticação;
- falhas no restauro de backups, incluindo escrita de ficheiros fora das pastas da aplicação (*Zip Slip*) ou execução de conteúdo manipulado;
- falhas no processamento de ficheiros Excel, PDF, imagens ou partilhas que permitam corrupção de dados, acesso indevido ou negação de serviço;
- exposição de ficheiros da aplicação através do `FileProvider`.

**Fora do âmbito:**

- Dispositivos desbloqueados, com *root*, ou comprometidos por *malware*.
- Acesso físico ao telemóvel por alguém que conheça o código de desbloqueio.
- Ficheiros de backup ZIP exportados pela própria pessoa e guardados sem proteção (o ZIP não é encriptado pela aplicação).
- Cópias de segurança do sistema Android (Google ou fabricante) que incluam os dados da aplicação, quando ativadas no dispositivo.
- Vulnerabilidades em bibliotecas de terceiros que já tenham correção disponível a montante; podes reportá-las também aos autores originais.
- Engenharia social, *spam* ou testes contra contas de terceiros.

## Modelo de segurança e privacidade (resumo real da implementação)

- A aplicação é **offline por omissão**: não tem permissão de Internet no manifesto e não inclui contas, servidor próprio, publicidade, análises estatísticas nem rastreio.
- Os dados ficam guardados localmente no dispositivo: base de dados Room/SQLite, preferências DataStore e ficheiros privados da aplicação (comprovativos e fotografias das leituras).
- Permissões declaradas: `POST_NOTIFICATIONS` (para lembretes, Android 13 ou superior) e `ACCESS_NETWORK_STATE` (para indicar se há ligação ao preparar um email). Não são pedidas permissões de câmara, contactos, armazenamento ou localização: a câmara, os ficheiros e os contactos são acedidos através dos seletores do sistema Android, com autorização temporária para o item escolhido.
- O bloqueio por biometria ou código é **opcional** e protege o acesso à interface. Não encripta a base de dados nem os ficheiros da aplicação; essa proteção depende do sistema operativo e do bloqueio do dispositivo.
- O reconhecimento de texto dos contadores usa um modelo incluído no APK (ML Kit, versão integrada), pelo que funciona sem ligação à Internet e sem enviar fotografias para fora do dispositivo. A leitura de PDFs partilhados é feita localmente (PDFBox).
- O backup manual (ZIP) contém pagamentos, leituras, emails associados às leituras, comprovativos e fotografias. **O ZIP não é encriptado** e deve ser guardado num local seguro. O restauro valida os caminhos das entradas e limpa ficheiros não referenciados.
- O sistema Android pode incluir os dados da aplicação nas cópias de segurança do dispositivo (a aplicação permite `allowBackup` e inclui base de dados, ficheiros e preferências nas regras de cópia). Se não quiseres isso, desativa a cópia de segurança do sistema (ou do fabricante) para esta aplicação nas definições do Android, quando essa opção estiver disponível.
- O envio de emails não é feito pela aplicação: é aberta a aplicação de email instalada, com a mensagem e a fotografia já preparadas, e o envio fica dependente dessa aplicação.
- Não existem credenciais, chaves ou tokens no repositório.

## Boas práticas para quem usa

- Mantém o telemóvel atualizado e protegido por bloqueio de ecrã.
- Ativa o bloqueio por biometria/código nas Definições da aplicação se partilhares o dispositivo.
- Exporta backups regularmente e guarda-os em local seguro; sempre que possível, guarda uma cópia fora do telemóvel.
- Confirma a origem dos ficheiros Excel, PDF ou backups antes de os importares ou restaurares — o restauro substitui os dados atuais.
- Remove dados reais de capturas de ecrã antes de as partilhares em pedidos ou discussões.
