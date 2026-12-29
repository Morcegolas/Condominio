# Como participar no Condomínio

Obrigado pelo interesse em ajudar! O **Condomínio** é uma aplicação gratuita e de código aberto para acompanhar os pagamentos do condomínio e a eletricidade da garagem. O objetivo é resolver problemas reais do dia a dia — e para isso precisamos tanto de quem programa como de quem vive estes problemas nos condomínios.

**Não é preciso saber programar para contribuir.** Um relato bem explicado ou uma necessidade real partilhada pode valer tanto como uma correção de código.

## Quem pode ajudar

- **Condóminos** que pagam quotas e extras (obras, seguros, fundos) e querem um acompanhamento mais simples.
- **Utilizadores de garagens partilhadas e carregadores de veículos elétricos** que dividem ou controlam consumos de eletricidade.
- **Administradores de condomínio** que conhecem bem os extratos, os emails e as dúvidas dos condóminos.
- **Programadores, designers e revisores** que queiram melhorar a aplicação, a interface ou a documentação.

## Formas de ajudar sem programar

1. **Partilhar necessidades reais** nas [Discussões](https://github.com/morcegolas/condominio/discussions) (categoria *Ideias*): descreve o problema que tens, como o resolves hoje e o que gostarias que a aplicação fizesse.
2. **Sugerir melhorias** com o formulário de [pedido de funcionalidade](https://github.com/morcegolas/condominio/issues/new?template=feature_request.yml).
3. **Relatar erros** com o formulário de [relato de erro](https://github.com/morcegolas/condominio/issues/new?template=bug_report.yml). Diz-nos o que fizeste, o que esperavas e o que aconteceu.
4. **Testar** a aplicação em diferentes telemóveis, versões do Android, tablets e modos claro/escuro.
5. **Rever textos** em português de Portugal e ajudar a tornar as instruções mais claras.
6. **Partilhar experiências** na categoria *Mostrar e dizer* das Discussões: como usas a aplicação, que truques descobriste, que melhoria te ajudou.

## Formas de ajudar com programação

1. Lê o [Código de Conduta](CODE_OF_CONDUCT.md) e este guia.
2. Abre um pedido ou uma discussão antes de começares alterações grandes, para alinharmos a abordagem.
3. Faz uma cópia do repositório para a tua conta GitHub e cria um ramo a partir de `main` (por exemplo, `correcao/lembrete-mensal`).
4. Prepara o ambiente:
   - Android Studio com **JDK 17** e **Android SDK 35**; ou
   - linha de comandos com `JAVA_HOME` e `ANDROID_HOME` configurados e o Gradle wrapper incluído no projeto.
5. Implementa a alteração com foco numa só coisa. Mantém o estilo do código existente (Kotlin, Jetpack Compose, Room, DataStore).
6. Adiciona ou atualiza testes unitários quando fizer sentido e corre:

   ```bash
   ./gradlew testDebugUnitTest
   ```

   No Windows:

   ```bat
   gradlew.bat testDebugUnitTest
   ```

7. Se alteraste a interface, confirma que funciona em telemóvel e, se possível, em tablet/ecrã largo e no modo escuro. Junta capturas de ecrã com **dados fictícios**.
8. Atualiza a documentação (README, CHANGELOG ou outras páginas) quando a alteração o justificar.
9. Abre um pedido de integração com o modelo próprio e explica o problema e a solução.

## Princípios do projeto

- **Gratuita e de código aberto**, licenciada sob a [GPL-3.0](LICENSE).
- **Offline e local por omissão**: sem contas, sem servidor próprio, sem publicidade e sem rastreio.
- **Simples e transparente**: funcionalidades reais, sem prometer o que não existe.
- **Em português de Portugal (PT-PT)** na interface, na documentação e nos materiais públicos.
- **Sem dados reais**: nunca uses dados pessoais ou reais em exemplos, testes, capturas ou pedidos.

## O que nunca deve ser incluído num contributo

- Chaves, palavras-passe, tokens, ficheiros `keystore`, `*.jks`, `*.keystore`, `keystore.properties`, `local.properties` ou ficheiros `.env`.
- Dados pessoais ou reais: nomes de condóminos, moradas, emails, telefones, matrículas, números de contador, extratos, backups reais, comprovativos ou fotografias de contadores reais.
- Capturas de ecrã feitas com o ambiente de utilização real.
- Pastas de compilação (`build/`, `.gradle/`), APKs ou outros ficheiros gerados.

Para capturas e exemplos, usa sempre **dados fictícios e coerentes**. Podes inspirar-te nos dados de demonstração das capturas do README: Condomínio das Oliveiras, Fração B · 3.º Dto., Garagem 14.

## Relatos de segurança

Não abras um pedido público para falhas de segurança. Segue as instruções em [SECURITY.md](SECURITY.md).

## Regras de convivência

Todos os espaços do projeto seguem o [Código de Conduta](CODE_OF_CONDUCT.md). Em resumo: respeita as pessoas, ouve com atenção e critica ideias, não pessoas.

## Licença dos contributos

Ao contribuíres, aceitas que os teus contributos sejam integrados no projeto e distribuídos sob a **GNU General Public License v3.0 (GPL-3.0)**, a mesma licença do repositório. Só submete conteúdo que tenhas o direito de partilhar.

## Dúvidas

Se tiveres dúvidas sobre o processo, abre uma discussão na categoria *Perguntas e respostas* ou comenta no teu pedido de integração. Respondemos conforme a disponibilidade — este é um projeto mantido de forma voluntária.
