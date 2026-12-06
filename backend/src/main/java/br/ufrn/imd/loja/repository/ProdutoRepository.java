package br.ufrn.imd.loja.repository;

import java.util.List;
import java.util.Optional;

import br.ufrn.imd.loja.model.Produto;

public interface ProdutoRepository
{
	Optional<Produto> buscar(int codigo);

	boolean existe(int codigo);

	Produto salvar(Produto produto);

	List<Produto> listar();

}
