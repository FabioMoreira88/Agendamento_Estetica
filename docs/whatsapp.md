# Ligar os avisos pelo WhatsApp

O sistema usa a API oficial do WhatsApp, oferecida pela Meta. Estes passos são feitos uma vez. Os nomes das telas da Meta mudam com frequência, então algum pode estar um pouco diferente.

## O que ter em mãos

- Um número de telefone só para os avisos, que receba SMS ou ligação. Ele não pode estar em uso no WhatsApp. Para manter um número que já está no WhatsApp Business do celular, é preciso contratar uma empresa parceira da Meta.
- Os dados da empresa e um cartão, porque a Meta cobra por mensagem. Os preços estão em [Preços do WhatsApp Business](https://whatsappbusiness.com/products/platform-pricing/).
- O sistema publicado em um endereço `https://`, para a Meta conseguir avisar o que aconteceu com cada mensagem.

## Na Meta

1. Entre no [painel de aplicativos da Meta](https://developers.facebook.com/apps) e crie um aplicativo. Escolha a opção de conversar com clientes pelo WhatsApp e crie o portfólio da empresa quando for pedido.
2. No menu do WhatsApp, abra a configuração da API e crie a conta do WhatsApp Business. Anote o **identificador da conta**.
3. No [Gerenciador do WhatsApp](https://business.facebook.com/wa/manage/), adicione o seu número, confirme-o com o código recebido e cadastre a forma de pagamento. Anote o **identificador do número**, que não é o próprio telefone.
4. Nas [configurações da empresa](https://business.facebook.com/settings), abra Usuários do sistema e crie um. Dê a ele controle total do aplicativo e da conta do WhatsApp.
5. Gere o **token de acesso** desse usuário, sem data de validade, com as permissões `whatsapp_business_messaging` e `whatsapp_business_management`. Ele só aparece uma vez.
6. Nas configurações básicas do aplicativo, copie a **chave secreta**.
7. Registre o número. A Meta só aceita este passo pela API. Escolha uma senha de 6 dígitos, guarde-a e rode, trocando o que está em maiúsculas (no Windows, use `curl.exe`):

   ```
   curl https://graph.facebook.com/v26.0/IDENTIFICADOR_DO_NUMERO/register -H "Authorization: Bearer TOKEN" -d messaging_product=whatsapp -d pin=SENHA
   ```

## No servidor

Preencha o `.env` e reinicie o sistema:

| Campo | O que colocar |
| --- | --- |
| `WHATSAPP_PHONE_NUMBER_ID` | Identificador do número |
| `WHATSAPP_ACCOUNT_ID` | Identificador da conta do WhatsApp Business |
| `WHATSAPP_TOKEN` | Token de acesso do usuário do sistema |
| `WHATSAPP_APP_SECRET` | Chave secreta do aplicativo |
| `WHATSAPP_VERIFY_TOKEN` | Uma senha longa que você inventa |

O token e a chave secreta dão acesso à conta da empresa. Não os envie por mensagem nem os coloque no repositório.

## De volta à Meta

1. Na configuração de webhooks do WhatsApp, informe o endereço `https://SEU_ENDERECO/api/v1/webhooks/whatsapp` e a mesma senha de `WHATSAPP_VERIFY_TOKEN`.
2. Assine o campo `messages`.
3. Publique o aplicativo, se o painel pedir.

## No sistema

1. Em Avisos, abra Textos do WhatsApp e clique em Enviar para aprovação. A situação de cada texto aparece na mesma tela.
2. Em Configurar avisos, ligue o envio pelo WhatsApp em cada unidade.
3. No cadastro de cada cliente, marque que ele aceita receber avisos pelo WhatsApp, depois de perguntar a ele.

## Se algo falhar

O histórico em Avisos mostra o motivo de cada falha. Um aviso que não sai pelo WhatsApp vai por e-mail, se o envio por e-mail estiver ligado.

| O que aparece | O que conferir |
| --- | --- |
| A Meta recusou a conta da empresa | O token, o registro do número (passo 7) e a forma de pagamento |
| A Meta ainda não aprovou o texto | A situação em Textos do WhatsApp |
| Nunca aparece "recebido em" | O endereço e a senha do webhook |
