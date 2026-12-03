# Histórico de melhorias — ISL Hub Android

O projeto é o cliente de teste independente do ISL Hub. As versões anteriores foram mantidas como artefatos; o projeto antigo ISL Ativador não foi alterado.

## v1.2.0

- Logo do ISL Hub com transparência real fora da marca circular, eliminando o fundo quadrado.
- Botões da tela de escolha mostrando somente o nome do aplicativo.
- Margem transparente excedente do ícone NewOne aparada e ícones apresentados em quadros de mesma dimensão.
- Ao concluir o download, abertura direta do instalador nativo do Android, sem o diálogo intermediário “Depois” e “Instalar”. O Android ainda exige confirmação final.
- Links diretos dos APKs continuam ausentes do cliente e são obtidos dinamicamente do backend.

## v1.3.0 — nova build de teste

- **Texto da seleção:** título “ESCOLHA SEU APLICATIVO”, seguido de “SEM MENSALIDADE”; o aviso “Selecione apenas um. Esta escolha não poderá ser alterada.” foi mantido.
- **Ícone SaimoTV:** asset substituído pela imagem/logo enviada pelo usuário, em 512 × 512 px, para que o conteúdo visível ocupe área equivalente aos outros ícones.
- **Rotação do celular:** alterações de orientação e tamanho de tela são tratadas sem recriar a Activity; a sessão validada e a tela atual devem permanecer ao alternar entre retrato e paisagem, sem pedir o token novamente.

## Segurança mantida

O endereço do APK de cada aplicativo continua vindo dinamicamente do backend depois da escolha, seguindo as verificações HTTPS/host existentes. Nenhum link direto de APK foi embutido no cliente.
