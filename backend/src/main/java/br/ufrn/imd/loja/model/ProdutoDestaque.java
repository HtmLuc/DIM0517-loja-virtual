package br.ufrn.imd.loja.model;

import java.math.BigDecimal;

public class ProdutoDestaque extends Produto
{
  public ProdutoDestaque(int codigo, BigDecimal preco, int estoque) {
    super(codigo, preco, estoque);
  }

  private int pontuacao;

  public int atualizarPontuacao(int unidadesVendidas)
  {
    this.pontuacao += unidadesVendidas / 10;
    return this.pontuacao;
  }
}
