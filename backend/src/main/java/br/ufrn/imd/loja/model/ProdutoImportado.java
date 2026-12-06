package br.ufrn.imd.loja.model;

import java.math.BigDecimal;

import br.ufrn.imd.loja.enums.TipoProduto;

public class ProdutoImportado extends Produto
{
	public ProdutoImportado(int codigo, BigDecimal preco, int estoque)
	{
		super(codigo, preco, estoque);
	}

	public ProdutoImportado(int codigo, BigDecimal preco)
	{
		this(codigo, preco, 0);
	}

	@Override
	public TipoProduto getTipo()
	{
		return TipoProduto.IMPORTADO;
	}
}
