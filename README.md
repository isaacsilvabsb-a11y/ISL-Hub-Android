# ISL Hub Android — cliente independente

Cliente Android independente para o backend ISL Hub. Não altera nem substitui o aplicativo ISL Ativador.

## Fluxo do aplicativo

1. A tela inicial usa a marca e o papel de parede do ISL Hub. O campo começa vazio; ao digitar, o app acrescenta `ISL-` e os hífens automaticamente. Também aceita token completo colado. São aceitos somente os caracteres do alfabeto de tokens configurado no servidor.
2. Ao tocar em **Validar Token**, se a permissão do Android para instalar apps desconhecidos ainda não estiver ativa para o ISL Hub, o app abre as configurações para que a pessoa a conceda. Ao retornar, o código digitado é validado automaticamente no servidor.
3. A tela de escolha mostra **“ESCOLHA SEU APLICATIVO”**, **“SEM MENSALIDADE”** e o aviso **“Selecione apenas um. Esta escolha não poderá ser alterada.”**. Os botões exibem somente o nome do aplicativo. A logo SaimoTV usa a referência enviada pelo usuário, dimensionada para a mesma área visual dos outros ícones.
4. Depois que o servidor confirmar a seleção, o próprio ISL Hub baixa o APK mostrando barra e porcentagem dentro do app. Os endereços de download não são fixados nem embutidos no cliente: o link é recebido do backend após a escolha, validado por HTTPS e pelos hosts autorizados e seguido através de redirecionamentos seguros. Não é exibida notificação de download do sistema.
5. Ao terminar o download, o ISL Hub abre diretamente o instalador nativo do Android. O Android ainda exige a confirmação final da instalação; a instalação silenciosa não está disponível para um app comum. Se a permissão de instalar apps desconhecidos tiver sido revogada durante o fluxo, o ISL Hub abre as configurações e tenta continuar automaticamente quando a pessoa voltar com a permissão ativa.
6. Mudanças de orientação e tamanho da tela são tratadas pela mesma Activity, para que girar o celular entre retrato e paisagem não apague a sessão validada nem peça o token novamente.

O app envia o identificador local persistente da instalação e os metadados básicos do dispositivo ao endpoint `/api/activate`. O cliente não contém `service_role`, token bootstrap, senha administrativa nem credenciais Supabase.

## Build de teste

Requer Android SDK 35, Build Tools 35.0.0, JDK 17+ e Gradle 8.9. O comando `gradle assembleDebug` gera `app/build/outputs/apk/debug/app-debug.apk`. O APK de depuração é para teste/sideload, não para publicação em loja.

## Build de produção (APK release)

O pacote-fonte inclui `keystore.properties.example`, mas não inclui a chave de assinatura. Copie esse modelo para `keystore.properties`, ajuste os campos usando sua cópia privada do keystore e mantenha ambos fora de repositórios públicos e backups compartilhados. Os arquivos reais de assinatura são ignorados pelo `.gitignore`.

Com JDK 17+, Android SDK 35 e Gradle 8.9, execute `./gradlew assembleRelease` (ou `gradle assembleRelease` se não houver wrapper). O APK assinado será gerado em `app/build/outputs/apk/release/app-release.apk`. Sem `keystore.properties` e o keystore indicado, a tarefa release falhará; não use assinatura debug para distribuição. Preserve o mesmo keystore e alias para futuras atualizações do aplicativo.

O arquivo `keystore.properties` e o keystore `.jks` são segredos separados do código-fonte. Faça cópias de segurança privadas dos dois e das senhas; perder a chave pode impedir que uma versão posterior atualize instalações assinadas com ela.
