export const VALUES_HELP = {
  title: 'Como funcionam os valores',
  paragraphs: [
    'Recebido é o dinheiro da cantina somado aos fiados que já foram pagos.',
    'Quando um fiado é pago, o valor soma no Recebido e ele fica marcado como Pago. Quando é perdoado, nada entra no caixa.',
    'O Total é o Recebido mais os Fiados que ainda estão em aberto.',
  ],
}

export const SAVE_HELP = {
  title: 'O que acontece ao salvar',
  paragraphs: [
    'O valor recebido entra no caixa na hora, como uma entrada da Cantina.',
    'Os fiados ficam anotados e só entram no caixa quando forem pagos.',
  ],
}

export const RESOLVE_HELP = {
  title: 'Recebi ou Perdoar?',
  paragraphs: [
    'Recebi: a pessoa pagou. O valor entra no caixa como entrada e o fiado sai da lista.',
    'Perdoar: a dívida foi perdoada. O fiado sai da lista e nada é lançado no caixa.',
  ],
}
