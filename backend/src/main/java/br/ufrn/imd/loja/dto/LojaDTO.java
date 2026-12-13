package br.ufrn.imd.loja.dto;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import br.ufrn.imd.loja.enums.TipoProduto;
import br.ufrn.imd.loja.model.Produto;
import br.ufrn.imd.loja.model.ProdutoDestaque;
import br.ufrn.imd.loja.model.ProdutoImportado;
import br.ufrn.imd.loja.service.exception.DadosInvalidosException;

public final class LojaDTO 
{
  private interface InputDTO<T> 
  {
    T toEntity();
    void validar();
  }

  private interface OutputDTO<T> 
  {
    // OutputDTO<T> fromEntity(T entidade);
  }

  private static Integer pontuacaoDe(final Produto entidade)
  {
    return entidade instanceof ProdutoDestaque destaque ? destaque.getPontuacao() : null;
  }

  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record ProdutoDTO(int codigo, BigDecimal preco, int estoque, TipoProduto tipo, Integer pontuacao)
    implements OutputDTO<Produto>
  {
    public static ProdutoDTO fromEntity(final Produto entidade) 
    {
      return new ProdutoDTO(entidade.getCodigo(), entidade.getPreco(), entidade.getEstoque(),
        entidade.getTipo(), pontuacaoDe(entidade));
    }

    @Override 
    public String toString() 
    {
      return "{codigo=" + codigo + ", preco=" + preco + ", estoque=" + estoque + ", tipo=" + tipo
        + (pontuacao != null ? ", pontuacao=" + pontuacao : "") + "}";
    }
  }

  // estoque é Integer (não primitivo) para ser opcional: ausente chega como null e vira 0
  public record CriarProdutoDTO(int codigo, BigDecimal preco, TipoProduto tipo, Integer estoque)
    implements InputDTO<Produto>
  {
    public CriarProdutoDTO
    {
      if (tipo == null)
      {
        tipo = TipoProduto.NORMAL;
      }
      if (estoque == null)
      {
        estoque = 0;
      }
    }

    public CriarProdutoDTO(int codigo, BigDecimal preco, TipoProduto tipo)
    {
      this(codigo, preco, tipo, null);
    }

    public CriarProdutoDTO(int codigo, BigDecimal preco)
    {
      this(codigo, preco, TipoProduto.NORMAL);
    }

    public Produto toEntity()
    {
      return switch (tipo)
      {
        case DESTAQUE -> new ProdutoDestaque(codigo, preco, estoque);
        case IMPORTADO -> new ProdutoImportado(codigo, preco, estoque);
        case NORMAL -> new Produto(codigo, preco, estoque);
      };
    }

    public void validar() 
    {
      if (codigo == 0)
      {
        throw new DadosInvalidosException("Código 0 não é permitido.");
      }
      if (preco == null || preco.signum() < 0)
      {
        throw new DadosInvalidosException("Preços negativos não são permitidos.");
      }
      if (estoque < 0)
      {
        throw new DadosInvalidosException("Estoque inicial negativo não é permitido.");
      }
    }

    @Override 
    public String toString() 
    {
      return "{codigo=" + codigo + ", preco=" + preco + ", tipo=" + tipo + ", estoque=" + estoque + "}";
    }
  }

  public record ProdutoEstoqueDTO(int codigo, int estoque) implements OutputDTO<Produto>
  {
    public static ProdutoEstoqueDTO fromEntity(final Produto entidade) 
    {
      return new ProdutoEstoqueDTO(entidade.getCodigo(), entidade.getEstoque());
    }
  }

  public record RetirarEstoqueDTO(int quantidade) implements InputDTO<Produto>
  {
    @Override
    public Produto toEntity() 
    {
      // TODO: remover esse contrato depois, criar uma nova interface?
      return new Produto(0, null, quantidade);
    }

    @Override
    public void validar() 
    {
      if (quantidade <= 0)
      {
        throw new DadosInvalidosException("Quantidade deve ser positiva.");
      }
    }
  }
  
  public record ItemVendaDTO(int codigo, int quantidade)
  {
    public void validar() 
    {
      if (codigo == 0)
      {
        throw new DadosInvalidosException("Código 0 não é permitido.");
      }
      if (quantidade <= 0) 
      {
        throw new DadosInvalidosException("Quantidade deve ser positiva.");
      }
    }
  }

  public record VendaDTO(List<ItemVendaDTO> itens)
  {
    public void validar() 
    {
      if (itens == null || itens.isEmpty())
      {
        throw new DadosInvalidosException("A venda deve ter pelo menos um item.");
      }
      for (final ItemVendaDTO item : itens)
      {
        if (item == null)
        {
          throw new DadosInvalidosException("Item da venda inválido.");
        }
        item.validar();
      }
    }
  }

  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record ItemVendidoDTO(int codigo, int quantidade, BigDecimal subtotal, int estoque, Integer pontuacao)
  {
    public static ItemVendidoDTO of(final Produto produto, final int quantidade, final BigDecimal subtotal)
    {
      return new ItemVendidoDTO(produto.getCodigo(), quantidade, subtotal, produto.getEstoque(),
        pontuacaoDe(produto));
    }
  }

  public record VendaRespostaDTO(BigDecimal total, List<ItemVendidoDTO> itens)
  {
  }

  // BigDecimal (não primitivo) para que um campo ausente chegue como null e seja rejeitado
  public record ReajusteDTO(BigDecimal taxa)
  {
  }
}
