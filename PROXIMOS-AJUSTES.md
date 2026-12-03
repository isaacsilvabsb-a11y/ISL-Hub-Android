# Acompanhamento de ajustes — ISL Hub

As alterações pedidas após o APK v1.2.0 foram implementadas na nova build de teste v1.3.0. Os APKs v1.1.0 e v1.2.0 foram preservados; o projeto antigo ISL Ativador não foi alterado.

## Concluído na v1.3.0

- **Tela de seleção:** acrescentado “SEM MENSALIDADE” abaixo de “ESCOLHA SEU APLICATIVO”, mantendo o aviso “Selecione apenas um. Esta escolha não poderá ser alterada.”
- **Ícone SaimoTV:** substituído pelo asset baseado na imagem/logo enviada pelo usuário, redimensionado para ocupar a mesma área visual que os outros ícones.
- **Rotação do celular:** a Activity trata as mudanças de orientação, tamanho e layout da tela sem ser recriada, preservando o estado da sessão ao alternar entre retrato e paisagem. A compilação e o manifesto foram verificados; não havia aparelho/emulador conectado para confirmar o comportamento por rotação real.

O cliente continua sem links diretos dos APKs dos aplicativos: os endereços são obtidos dinamicamente do backend após a escolha e passam pelas verificações HTTPS/host.

## Próximos ajustes

Nenhuma nova pendência informada até o momento.

## Referências recebidas

- [Imagem compartilhada do Saimo TV](https://chatgpt.com/s/m_6b0a45a146b48191aa8cded456033166): usada para substituir o ícone pequeno.
- [Segunda imagem compartilhada](https://chatgpt.com/s/m_6b0a464b15d8819195d4b67b4df2b886): a página não carregou a imagem nesta sessão.
