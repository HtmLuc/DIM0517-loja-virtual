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
import br.ufrn.imd.loja.service.exception.DadosInvalidosException;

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

	@Test
	void cadastrarProdutoRejeitaPrecoNegativoENaoCadastra()
	{
		assertThrows(DadosInvalidosException.class,
				() -> this.servico.cadastrarProduto(new LojaDTO.CriarProdutoDTO(123, new BigDecimal("-1"))));

		assertThrows(ProdutoNaoEncontradoException.class, () -> this.servico.consultarEstoque(123));
	}

	@Test
	void cadastrarProdutoRejeitaPrecoNegativoFracionario()
	{
		assertThrows(DadosInvalidosException.class,
				() -> this.servico.cadastrarProduto(new LojaDTO.CriarProdutoDTO(123, new BigDecimal("-0.5"))));

		assertThrows(ProdutoNaoEncontradoException.class, () -> this.servico.consultarEstoque(123));
	}

	@Test
	void cadastrarProdutoRejeitaPrecoAusente()
	{
		assertThrows(DadosInvalidosException.class,
				() -> this.servico.cadastrarProduto(new LojaDTO.CriarProdutoDTO(123, null)));
	}

	@Test
	void cadastrarProdutoAceitaPrecoZero()
	{
		final var produto = this.servico.cadastrarProduto(new LojaDTO.CriarProdutoDTO(123, BigDecimal.ZERO));

		assertEquals(123, produto.codigo());
	}

	@Test
	void entradaRejeitaQuantidadeZeroENegativaENaoAlteraEstoque()
	{
		cadastrarComEstoque(123, "59.90", 15);

		assertThrows(DadosInvalidosException.class,
				() -> this.servico.adicionarAoEstoque(123, new LojaDTO.RetirarEstoqueDTO(0)));
		assertThrows(DadosInvalidosException.class,
				() -> this.servico.adicionarAoEstoque(123, new LojaDTO.RetirarEstoqueDTO(-5)));

		assertEquals(15, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void saidaRejeitaQuantidadeZeroENegativaENaoAlteraEstoque()
	{
		cadastrarComEstoque(123, "59.90", 15);

		assertThrows(DadosInvalidosException.class,
				() -> this.servico.retirarDoEstoque(123, new LojaDTO.RetirarEstoqueDTO(0)));
		assertThrows(DadosInvalidosException.class,
				() -> this.servico.retirarDoEstoque(123, new LojaDTO.RetirarEstoqueDTO(-5)));

		assertEquals(15, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void saidaComQuantidadeZeroEmProdutoInexistenteRetornaDadosInvalidos()
	{
		assertThrows(DadosInvalidosException.class,
				() -> this.servico.retirarDoEstoque(999, new LojaDTO.RetirarEstoqueDTO(0)));
	}

	@Test
	void vendaRejeitaQuantidadeZeroENegativa()
	{
		cadastrarComEstoque(123, "59.90", 15);

		assertThrows(DadosInvalidosException.class,
				() -> this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(new LojaDTO.ItemVendaDTO(123, 0)))));
		assertThrows(DadosInvalidosException.class,
				() -> this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(new LojaDTO.ItemVendaDTO(123, -2)))));

		assertEquals(15, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void vendaComUmItemInvalidoNaoAlteraEstoqueDeNenhumItem()
	{
		cadastrarComEstoque(123, "59.90", 15);
		cadastrarComEstoque(456, "69.90", 8);

		assertThrows(DadosInvalidosException.class,
				() -> this.servico.realizarVenda(new LojaDTO.VendaDTO(List.of(
						new LojaDTO.ItemVendaDTO(123, 2), new LojaDTO.ItemVendaDTO(456, 0)
				))));

		assertEquals(15, this.servico.consultarEstoque(123).estoque());
		assertEquals(8, this.servico.consultarEstoque(456).estoque());
	}

	@Test
	void cadastrarProdutoComEstoqueInicialCriaComEssaQuantidade()
	{
		final var resposta = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"), TipoProduto.NORMAL, 20)
		);

		assertEquals(20, resposta.estoque());
		assertEquals(20, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void cadastrarProdutoSemEstoqueInicialCriaComEstoqueZero()
	{
		final var resposta = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"), TipoProduto.NORMAL, null)
		);

		assertEquals(0, resposta.estoque());
		assertEquals(0, this.servico.consultarEstoque(123).estoque());
	}

	@Test
	void cadastrarProdutoComEstoqueInicialNegativoLancaErroENaoCadastra()
	{
		assertThrows(DadosInvalidosException.class, () -> this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"), TipoProduto.NORMAL, -1)
		));

		assertThrows(ProdutoNaoEncontradoException.class, () -> this.servico.consultarEstoque(123));
	}

	@Test
	void cadastrarProdutoComEstoqueInicialZeroEhPermitido()
	{
		final var resposta = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"), TipoProduto.NORMAL, 0)
		);

		assertEquals(0, resposta.estoque());
	}

	@Test
	void cadastrarProdutoDestaqueComEstoqueInicialMantemPontuacaoInicial()
	{
		final var resposta = this.servico.cadastrarProduto(
			new LojaDTO.CriarProdutoDTO(123, new BigDecimal("59.90"), TipoProduto.DESTAQUE, 20)
		);

		assertEquals(20, resposta.estoque());
		assertEquals(TipoProduto.DESTAQUE, resposta.tipo());
		assertEquals(10, resposta.pontuacao());
	}
}
