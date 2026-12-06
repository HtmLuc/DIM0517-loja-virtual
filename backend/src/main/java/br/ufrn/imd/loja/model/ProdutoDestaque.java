package br.ufrn.imd.loja.model;

import java.math.BigDecimal;

import br.ufrn.imd.loja.enums.TipoProduto;

public class ProdutoDestaque extends Produto
{
	public static final int PONTUACAO_INICIAL = 10;
	public static final int UNIDADES_POR_PONTO = 10;

	private int pontuacao;

	public ProdutoDestaque(int codigo, BigDecimal preco, int estoque)
	{
		super(codigo, preco, estoque);
		this.pontuacao = PONTUACAO_INICIAL;
	}

	public ProdutoDestaque(int codigo, BigDecimal preco)
	{
		this(codigo, preco, 0);
	}

	public int getPontuacao()
	{
		return pontuacao;
	}

	@Override
	public TipoProduto getTipo()
	{
		return TipoProduto.DESTAQUE;
	}

	@Override
	public void registrarVenda(int unidadesVendidas)
	{
		super.registrarVenda(unidadesVendidas);
		this.pontuacao += unidadesVendidas / UNIDADES_POR_PONTO;
	}
}
