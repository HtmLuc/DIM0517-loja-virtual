package br.ufrn.imd.loja.service.exception;

public class EstoqueInsuficienteException extends RuntimeException
{
  public EstoqueInsuficienteException(String message) 
  {
    super(message);
  }
  
}
