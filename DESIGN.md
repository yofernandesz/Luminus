# Luminus · Aurora Luminosa

## Overview

Painel de um instrumento de luz. O mostrador combina marcas graduadas, halo suave e arco aberto azul a roxo. O número ocupa o centro e a classificação fica logo abaixo. Cards de superfície e contorno discretos organizam a análise e o histórico.

## Colors

Os arquivos `values/colors.xml` e `values-night/colors.xml` definem a paleta. Os estilos XML, os drawables e as Views de desenho consomem esses mesmos recursos.

| Papel | Claro | Escuro |
| --- | --- | --- |
| Fundo | #F7FAFF | #0C1027 |
| Superfície | #E9EFFF | #171B3B |
| Roxo | #6544C5 | #7C5CFF |
| Azul | #3588E8 | #74DEFF |
| Texto principal | #17162E | #F7F8FF |
| Texto secundário | #555A78 | #BAC2E2 |

## Typography

Tipografia nativa Android com peso leve na medição, médio nos títulos e regular na leitura. A interface usa português brasileiro, formatação local e rótulos textuais para estados, unidades e faixa de iluminação.

## Layout

O painel tem largura máxima de 680 dp, margens de 20 dp e rolagem dentro da área segura do sistema. O medidor é mais compacto em paisagem. As estatísticas se empilham em telas estreitas com fonte ampliada.

## Elevation & Depth

Cards com elevação de 2 dp e contorno de 1 dp. O halo permanece concentrado no mostrador.

## Shapes

O card de medição usa cantos de 28 dp. Os outros cards usam 24 dp, e o botão de tema usa 16 dp.

## Components

- O botão de tema tem área de toque de 48 dp, foco visível, identificação da ação, dica e ripple nativos.
- A primeira leitura tem um estado de espera. Se o sensor estiver indisponível, a tela mostra a explicação e recolhe o medidor e os cards dependentes.
- A animação do anel interpola o desenho. O valor e as amostras vêm diretamente do sensor. As transições de entrada e atualização respeitam a configuração de animação do Android.
- O arco logarítmico cobre até 100.000 lux. Um marcador acompanha a animação da leitura.
- O histórico preenche a área sob a curva e mostra 60 segundos de tempo real. Pausas aparecem como interrupções na linha.
- O botão de medição fica disponível após a primeira leitura. Ao pausar, o painel mantém o valor, o gráfico e as estatísticas visíveis durante a consulta, inclusive ao girar a tela.
- O card “O que fazer agora” identifica a faixa atual e apresenta três atividades com descrições breves. As linhas usam a cor de fundo do tema, o contorno dos cards e um traço com o azul e o roxo do mostrador. Elas entram em sequência quando a faixa muda. Com as animações desativadas, aparecem de imediato. Durante a pausa, acompanham a leitura congelada.

## Abertura

A arte da varinha aparece no cabeçalho com os cantos recortados e no ícone adaptativo com margem para a máscara do Android. Na abertura, a inclinação da imagem parte da mão. Um traço dourado percorre a espiral até a estrela, seguido do nome Luminus em peso médio e da transição para o painel.

As cores da abertura vêm dos recursos `launch_*` em `values/colors.xml`. O fundo violeta profundo vale nos dois temas, com halo roxo, traço dourado e texto marfim. A sequência dura cerca de 1,6 segundo e roda ao iniciar uma nova instância da tela. O painel abre direto quando o Android desativa as animações ou restaura a tela.
