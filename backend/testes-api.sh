BASE_URL="${1:-http://localhost:8080/api/v1/loja}"
RESPOSTA="$(mktemp)"
falhas=0

testar()
{
	local nome="$1" esperado="$2" metodo="$3" caminho="$4" corpo="$5" trecho="$6"
	local args=(-s -o "$RESPOSTA" -w '%{http_code}' -X "$metodo" "$BASE_URL$caminho")

	if [ -n "$corpo" ]; then
		args+=(-H 'Content-Type: application/json' -d "$corpo")
	fi

	local status
	status=$(curl "${args[@]}")

	if [ "$status" != "$esperado" ]; then
		echo "FALHOU: $nome (esperado $esperado, recebido $status)"
		cat "$RESPOSTA"; echo
		falhas=$((falhas + 1))
	elif [ -n "$trecho" ] && ! grep -q "$trecho" "$RESPOSTA"; then
		echo "FALHOU: $nome (resposta sem $trecho)"
		cat "$RESPOSTA"; echo
		falhas=$((falhas + 1))
	else
		echo "OK: $nome ($status)"
	fi
}

# POST /produto
testar "Cadastrar produto"            200 POST /produto '{"codigo":101,"preco":59.90}' '"estoque":0'
testar "Cadastrar produto repetido"   409 POST /produto '{"codigo":101,"preco":59.90}'

# POST /produto com estoque inicial
testar "Cadastrar com estoque inicial"          200 POST /produto '{"codigo":201,"preco":59.90,"tipo":"NORMAL","estoque":20}' '"estoque":20'
testar "Consultar estoque inicial"              200 GET  /produto/201/estoque '' '"estoque":20'
testar "Cadastrar sem estoque inicial"          200 POST /produto '{"codigo":202,"preco":59.90,"tipo":"NORMAL"}' '"estoque":0'
testar "Cadastrar com estoque inicial negativo" 400 POST /produto '{"codigo":203,"preco":59.90,"estoque":-1}'
testar "Estoque negativo não cadastra"          404 GET  /produto/203/estoque

# GET /produto/{codigo}/estoque
testar "Consultar estoque"             200 GET  /produto/101/estoque '' '"estoque":0'
testar "Consultar produto inexistente" 404 GET /produto/999/estoque

# PUT /produto/{codigo}/entrada
testar "Entrada de estoque"           200 PUT  /produto/101/entrada '{"quantidade":10}' '"estoque":10'
testar "Entrada com quantidade zero"  400 PUT  /produto/101/entrada '{"quantidade":0}'

# PUT /produto/{codigo}/saida
testar "Saída de estoque"             200 PUT  /produto/101/saida '{"quantidade":3}' '"estoque":7'
testar "Saída acima do estoque"       409 PUT  /produto/101/saida '{"quantidade":100}'

# POST /venda
testar "Venda"                        201 POST /venda '{"itens":[{"codigo":101,"quantidade":2}]}' '"estoque":5'
testar "Venda de produto inexistente" 404 POST /venda '{"itens":[{"codigo":999,"quantidade":1}]}'

rm -f "$RESPOSTA"

if [ "$falhas" -gt 0 ]; then
	echo "$falhas teste(s) da API falharam"
	exit 1
fi
echo "Todos os testes da API passaram"