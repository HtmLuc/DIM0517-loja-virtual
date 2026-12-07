package br.ufrn.imd.loja.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

import br.ufrn.imd.loja.enums.TipoProduto;

public class ProdutoImportado extends Produto
{
	private static final BigDecimal CEM = BigDecimal.valueOf(100);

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

	/**
	 * Reajusta o preço pela taxa percentual informada (ex.: 10.5 = 10,5%),
	 * arredondando para 2 casas decimais.
	 */
	public void reajustarPreco(BigDecimal taxaPercentual)
	{
		final BigDecimal acrescimo = getPreco().multiply(taxaPercentual).divide(CEM);
		setPreco(getPreco().add(acrescimo).setScale(2, RoundingMode.HALF_UP));
	}
}
