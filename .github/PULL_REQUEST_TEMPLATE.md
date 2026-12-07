## O que muda

<!-- Descreva em 1-3 linhas. -->

## Checklist

- [ ] Cenários novos têm tag de camada (`@smoke`, `@regression` ou `@e2e`) e de domínio
- [ ] Cada cenário cria seus próprios dados e registra a limpeza em `recursos`
- [ ] Sem dados fixos, senhas ou tokens no código
- [ ] Mensagens e status conferem com a documentação da API
- [ ] `mvn test -Dkarate.env=local` passa na minha máquina
