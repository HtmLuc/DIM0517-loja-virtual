package br.ufrn.imd.loja.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.ufrn.imd.loja.dto.LojaDTO;
import br.ufrn.imd.loja.enums.TipoProduto;
import br.ufrn.imd.loja.repository.ProdutoRepositoryImpl;
import br.ufrn.imd.loja.service.exception.DadosInvalidosException;
import br.ufrn.imd.loja.service.exception.EstoqueInsuficienteException;
import br.ufrn.imd.loja.service.exception.ProdutoJaExisteException;
import br.ufrn.imd.loja.service.exception.ProdutoNaoEncontradoException;

class LojaServiceTest
{
	private ProdutoRepositoryImpl repositorio;
	private LojaService servico;

	@BeforeEach
	void setUp()
	{
		this.repositorio = new ProdutoRepositoryImpl();
		this.servico = new LojaService(this.repositorio);
	}

	private void cadastrarComEstoque(final int codigo, final String preco, final int estoque)
	{
		this.servico.cadastrarProduto(new LojaDTO.CriarProdutoDTO(codigo, new BigDecimal(preco)));
		this.servico.adicionarAoEstoque(codigo, new LojaDTO.RetirarEstoqueDTO(estoque));
	}

	@Test
	void cadastrarProdutoCriaComCodigoPrecoEEstoqueZero()
	{
		final var produto = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"))
		);

		assertEquals(123, produto.codigo());
		assertEquals(0, new BigDecimal("59.90").compareTo(produto.preco()));
		assertEquals(0, produto.estoque());
	}

	@Test
	void cadastrarProdutoRejeitaCodigoJaCadastrado()
	{
		final var dto = new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"));
		this.servico.cadastrarProduto(dto);

		assertThrows(ProdutoJaExisteException.class, () -> this.servico.cadastrarProduto(dto));
	}

	@Test
	void consultarEstoqueRetornaEstoqueCorreto()
	{
		cadastrarComEstoque(123, "59.90", 15);

		assertEquals(15, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void consultarEstoqueDeProdutoInexistenteLancaErro()
	{
		assertThrows(ProdutoNaoEncontradoException.class, () -> this.servico.consultarEstoque(999));
	}

	@Test
	void entradaDeEstoqueAcrescentaQuantidade()
	{
		cadastrarComEstoque(123, "59.90", 15);

		final var resposta = this.servico.adicionarAoEstoque(123, new LojaDTO.RetirarEstoqueDTO(10));

		assertEquals(25, resposta.estoque());
	}

	@Test
	void entradaDeEstoqueDeProdutoInexistenteLancaErro()
	{
		assertThrows(ProdutoNaoEncontradoException.class,
			() -> this.servico.adicionarAoEstoque(999, new LojaDTO.RetirarEstoqueDTO(10)));
	}

	@Test
	void saidaDeEstoqueSubtraiQuantidade()
	{
		cadastrarComEstoque(123, "59.90", 15);

		final var resposta = this.servico.retirarDoEstoque(123, new LojaDTO.RetirarEstoqueDTO(10));

		assertEquals(5, resposta.estoque());
	}

	@Test
	void saidaDeEstoqueDeProdutoInexistenteLancaErro()
	{
		assertThrows(ProdutoNaoEncontradoException.class,
			() -> this.servico.retirarDoEstoque(999, new LojaDTO.RetirarEstoqueDTO(10)));
	}

	@Test
	void saidaMaiorQueEstoqueLancaErroENaoAlteraEstoque()
	{
		cadastrarComEstoque(123, "59.90", 15);

		final var erro = assertThrows(EstoqueInsuficienteException.class,
			() -> this.servico.retirarDoEstoque(123, new LojaDTO.RetirarEstoqueDTO(20)));

		assertEquals("Estoque insuficiente para o produto 123", erro.getMessage());
		assertEquals(15, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void saidaIgualAoEstoqueZeraEstoque()
	{
		cadastrarComEstoque(123, "59.90", 15);

		final var resposta = this.servico.retirarDoEstoque(123, new LojaDTO.RetirarEstoqueDTO(15));

		assertEquals(0, resposta.estoque());
	}

	@Test
	void vendaBaixaEstoqueDeTodosOsItensECalculaTotal()
	{
		cadastrarComEstoque(123, "59.90", 15);
		cadastrarComEstoque(456, "69.90", 8);

		final var resposta = this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
			new LojaDTO.ItemVendaDTO(123, 2), new LojaDTO.ItemVendaDTO(456, 1)
		)));

		assertEquals(0, new BigDecimal("189.70").compareTo(resposta.total()));
		assertEquals(13, this.servico.consultarEstoque(123).estoque());
		assertEquals(7, this.servico.consultarEstoque(456).estoque());
	}

	@Test
	void vendaComProdutoInexistenteNaoAlteraEstoqueDeNenhumItem()
	{
		cadastrarComEstoque(123, "59.90", 15);
		cadastrarComEstoque(456, "69.90", 8);

		assertThrows(ProdutoNaoEncontradoException.class,
			() -> this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
				new LojaDTO.ItemVendaDTO(123, 2), new LojaDTO.ItemVendaDTO(456, 1),
				new LojaDTO.ItemVendaDTO(999, 1)
			))));

		assertEquals(15, this.servico.consultarEstoque(123).estoque());
		assertEquals(8, this.servico.consultarEstoque(456).estoque());
	}

	@Test
	void vendaComEstoqueInsuficienteNaoAlteraEstoqueDeNenhumItem()
	{
		cadastrarComEstoque(123, "59.90", 15);
		cadastrarComEstoque(456, "69.90", 8);

		final var erro = assertThrows(EstoqueInsuficienteException.class,
			() -> this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
				new LojaDTO.ItemVendaDTO(123, 2), new LojaDTO.ItemVendaDTO(456, 9)
			))));

		assertEquals("Estoque insuficiente para o produto 456", erro.getMessage());
		assertEquals(15, this.servico.consultarEstoque(123).estoque());
		assertEquals(8, this.servico.consultarEstoque(456).estoque());
	}

	@Test
	void vendaComItensRepetidosSomaQuantidadesAoValidarEstoque()
	{
		cadastrarComEstoque(123, "59.90", 5);

		assertThrows(EstoqueInsuficienteException.class,
			() -> this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
				new LojaDTO.ItemVendaDTO(123, 3), new LojaDTO.ItemVendaDTO(123, 3)
			))));

		assertEquals(5, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void vendaQueZeraEstoqueEhPermitida()
	{
		cadastrarComEstoque(123, "59.90", 5);

		this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(new LojaDTO.ItemVendaDTO(123, 5))));

		assertEquals(0, this.servico.consultarEstoque(123).estoque());
	}

	private void cadastrarDestaqueComEstoque(final int codigo, final String preco, final int estoque)
	{
		this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(codigo, new BigDecimal(preco), TipoProduto.DESTAQUE));
		this.servico.adicionarAoEstoque(codigo, new LojaDTO.RetirarEstoqueDTO(estoque));
	}

	@Test
	void cadastrarProdutoDestaqueCriaComDezPontos()
	{
		final var resposta = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"), TipoProduto.DESTAQUE)
		);

		assertEquals(TipoProduto.DESTAQUE, resposta.tipo());
		assertEquals(10, resposta.pontuacao());
		assertEquals(0, resposta.estoque());
	}

	@Test
	void cadastrarProdutoSemTipoCriaProdutoNormal()
	{
		final var resposta = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"), null)
		);

		assertEquals(TipoProduto.NORMAL, resposta.tipo());
		assertNull(resposta.pontuacao());
	}

	@Test
	void vendaDeProdutoDestaqueSomaUmPontoACadaDezUnidades()
	{
		cadastrarDestaqueComEstoque(123, "10.00", 100);

		final var resposta = this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
			new LojaDTO.ItemVendaDTO(123, 54)
		)));

		assertEquals(15, resposta.itens().get(0).pontuacao());
		assertEquals(46, resposta.itens().get(0).estoque());
	}

	@Test
	void vendaDeMenosDeDezUnidadesNaoSomaPontos()
	{
		cadastrarDestaqueComEstoque(123, "10.00", 100);

		final var resposta = this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
			new LojaDTO.ItemVendaDTO(123, 9)
		)));

		assertEquals(10, resposta.itens().get(0).pontuacao());
	}

	@Test
	void vendaComItensRepetidosDeProdutoDestaqueSomaQuantidadesParaPontuar()
	{
		cadastrarDestaqueComEstoque(123, "10.00", 100);

		final var resposta = this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
			new LojaDTO.ItemVendaDTO(123, 6), new LojaDTO.ItemVendaDTO(123, 6)
		)));

		assertEquals(11, resposta.itens().get(0).pontuacao());
	}

	@Test
	void vendaDeProdutoNormalNaoInformaPontuacao()
	{
		cadastrarComEstoque(123, "10.00", 100);

		final var resposta = this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
			new LojaDTO.ItemVendaDTO(123, 54)
		)));

		assertNull(resposta.itens().get(0).pontuacao());
	}

	private void cadastrar(final int codigo, final String preco, final TipoProduto tipo)
	{
		this.servico.cadastrarProduto(new LojaDTO.CriarProdutoDTO(codigo, new BigDecimal(preco), tipo));
	}

	@Test
	void cadastrarProdutoImportadoCriaComTipoImportado()
	{
		final var resposta = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("200.00"), TipoProduto.IMPORTADO)
		);

		assertEquals(123, resposta.codigo());
		assertEquals(TipoProduto.IMPORTADO, resposta.tipo());
		assertEquals(0, new BigDecimal("200.00").compareTo(resposta.preco()));
		assertEquals(0, resposta.estoque());
		assertNull(resposta.pontuacao());
	}

	@Test
	void reajusteAplicaTaxaAoPrecoDoProdutoImportado()
	{
		cadastrar(123, "200.00", TipoProduto.IMPORTADO);

		final var resposta = this.servico.reajustarPrecoImportados(new BigDecimal("10.5"));

		assertEquals(1, resposta.size());
		assertEquals(123, resposta.get(0).codigo());
		assertEquals(new BigDecimal("221.00"), resposta.get(0).preco());
	}

	@Test
	void reajusteArredondaPrecoParaDuasCasas()
	{
		cadastrar(123, "59.90", TipoProduto.IMPORTADO);

		final var resposta = this.servico.reajustarPrecoImportados(new BigDecimal("10.5"));

		assertEquals(new BigDecimal("66.19"), resposta.get(0).preco());
	}

	@Test
	void reajusteNaoAlteraProdutosNormalEDestaque()
	{
		cadastrar(1, "200.00", TipoProduto.IMPORTADO);
		cadastrar(2, "100.00", TipoProduto.NORMAL);
		cadastrar(3, "50.00", TipoProduto.DESTAQUE);

		final var resposta = this.servico.reajustarPrecoImportados(new BigDecimal("10.5"));

		assertEquals(1, resposta.size());
		assertEquals(TipoProduto.IMPORTADO, resposta.get(0).tipo());
		assertEquals(new BigDecimal("221.00"), this.repositorio.buscar(1).orElseThrow().getPreco());
		assertEquals(new BigDecimal("100.00"), this.repositorio.buscar(2).orElseThrow().getPreco());
		assertEquals(new BigDecimal("50.00"), this.repositorio.buscar(3).orElseThrow().getPreco());
	}

	@Test
	void reajusteSemImportadosCadastradosRetornaListaVazia()
	{
		cadastrar(2, "100.00", TipoProduto.NORMAL);
		cadastrar(3, "50.00", TipoProduto.DESTAQUE);

		final var resposta = this.servico.reajustarPrecoImportados(new BigDecimal("10.5"));

		assertTrue(resposta.isEmpty());
	}

	@Test
	void reajusteSemTaxaLancaErro()
	{
		cadastrar(123, "200.00", TipoProduto.IMPORTADO);

		assertThrows(DadosInvalidosException.class, () -> this.servico.reajustarPrecoImportados(null));
	}

}
