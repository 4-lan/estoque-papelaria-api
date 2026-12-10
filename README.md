
# 📦 Sistema de Gerenciamento de Estoque

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-316192?style=for-the-badge&logo=postgresql&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)

## 📖 Sobre o projeto

API REST desenvolvida para atender às necessidades reais de gerenciamento de estoque de uma papelaria e loja de presentes.

O projeto surgiu da necessidade de substituir controles manuais por uma solução centralizada, segura e eficiente, permitindo o acompanhamento de produtos, movimentações de estoque, usuários e operações comerciais.

A aplicação foi desenvolvida com foco em segurança, integridade dos dados, organização do código e aplicação de regras de negócio presentes no cotidiano de pequenos estabelecimentos comerciais.

## 🎯 Objetivos

- Automatizar o controle de estoque.
- Reduzir erros operacionais.
- Centralizar informações sobre produtos.
- Monitorar entradas e saídas de mercadorias.
- Identificar produtos com estoque baixo.
- Controlar o acesso às funcionalidades do sistema.
- Auxiliar na tomada de decisões gerenciais.

## 🚀 Funcionalidades

### Gerenciamento de produtos

- Cadastro de produtos.
- Consulta e atualização de produtos.
- Busca por nome e categoria.
- Controle de preço de custo e venda.
- Controle de estoque mínimo.
- Ativação e desativação de produtos.
- Identificação por código único.

### Gerenciamento de categorias

- Cadastro de categorias.
- Listagem de categorias.
- Atualização de informações.
- Exclusão de categorias.
- Associação entre produtos e categorias.

### Movimentações de estoque

- Registro de entradas de mercadorias.
- Registro de saídas de mercadorias.
- Validação de estoque disponível.
- Histórico de movimentações.
- Consulta de movimentações por produto.
- Consulta de movimentações por período.
- Ajuste de estoque mediante contagem física.

### Dashboard gerencial

- Quantidade total de produtos.
- Quantidade de produtos ativos.
- Identificação de produtos com estoque baixo.
- Valor total do estoque.

### Gerenciamento de usuários

- Cadastro de usuários.
- Atualização de informações.
- Controle de usuários ativos e inativos.
- Gerenciamento de perfis de acesso.
- Redefinição de senhas de funcionários.
- Inicialização de administrador através de variáveis de ambiente.

### Segurança

- Autenticação baseada em JWT.
- Autorização baseada em perfis de acesso.
- Hash de senhas utilizando BCrypt.
- Validação de senhas.
- Proteção de endpoints com Spring Security.
- Controle de versão dos tokens.
- Proteção de credenciais através de variáveis de ambiente.

## 🔐 Controle de acesso

O sistema possui dois perfis de acesso:

### ADMIN

Responsável pelo gerenciamento administrativo e operacional do sistema.

### FUNCIONARIO

Responsável pelas operações autorizadas relacionadas à consulta de produtos e saída de mercadorias.

| Funcionalidade | ADMIN | FUNCIONARIO |
|---|:---:|:---:|
| Consultar produtos | ✅ | ✅ |
| Cadastrar produtos | ✅ | ❌ |
| Atualizar produtos | ✅ | ❌ |
| Registrar entrada de estoque | ✅ | ❌ |
| Registrar saída de estoque | ✅ | ✅ |
| Ajustar estoque | ✅ | ❌ |
| Acessar informações de custo | ✅ | ❌ |
| Gerenciar usuários | ✅ | ❌ |

## 📋 Regras de negócio

- Produtos devem estar associados a uma categoria existente.
- O código de identificação de um produto deve ser único.
- Produtos inativos não podem ser movimentados.
- Saídas não podem ultrapassar a quantidade disponível em estoque.
- Funcionários não podem registrar entradas de mercadorias.
- Funcionários não podem alterar informações dos produtos.
- Informações de custo são restritas ao perfil administrativo.
- Ajustes de estoque devem gerar registros de movimentação.
- Senhas não são armazenadas em texto puro.
- Credenciais sensíveis não são versionadas no repositório.

## 🛠️ Tecnologias utilizadas

| Tecnologia | Finalidade |
|---|---|
| Java 21 | Linguagem de programação |
| Spring Boot | Desenvolvimento da aplicação |
| Spring Web | Construção da API REST |
| Spring Data JPA | Persistência de dados |
| Hibernate | Mapeamento objeto-relacional |
| Spring Security | Autenticação e autorização |
| JWT | Autenticação baseada em tokens |
| BCrypt | Hash de senhas |
| PostgreSQL | Banco de dados relacional |
| Flyway | Versionamento do banco de dados |
| Bean Validation | Validação de dados |
| Lombok | Redução de código repetitivo |
| Maven | Gerenciamento de dependências |
| Git e GitHub | Controle de versão |

## 🏗️ Arquitetura

O projeto utiliza uma arquitetura em camadas, promovendo a separação de responsabilidades e facilitando a manutenção e evolução da aplicação.

```text
src/main/java/br/com/papelaria/estoque/
│
├── config/
├── controller/
├── dto/
│   ├── request/
│   ├── response/
│   └── update/
├── entity/
│   └── enums/
├── exception/
├── repository/
├── service/
├── util/
└── EstoqueApplication.java
```

### Responsabilidades das camadas

| Camada | Responsabilidade |
|---|---|
| Controller | Recebimento e processamento de requisições HTTP |
| Service | Implementação das regras de negócio |
| Repository | Comunicação com o banco de dados |
| Entity | Representação das entidades do domínio |
| DTO | Transferência e validação de dados |
| Config | Configurações de segurança e infraestrutura |
| Exception | Tratamento centralizado de exceções |
| Util | Funcionalidades auxiliares |

### Fluxo da aplicação

```mermaid
flowchart LR
    A[Cliente] --> B[Spring Security]
    B --> C[Controller]
    C --> D[Service]
    D --> E[Repository]
    E --> F[(PostgreSQL)]
```

## 🗄️ Banco de dados

O banco de dados utiliza PostgreSQL, com versionamento de estrutura através do Flyway.

### Principais entidades

- Categoria
- Produto
- MovimentacaoEstoque
- Usuario
- Venda
- ItemVenda
- PagamentoVenda

### Migrations

```text
src/main/resources/db/migration/
├── V1__estrutura_inicial.sql
├── V2__adicionar_versao_token.sql
└── V3__criar_tabelas_vendas.sql
```

As migrations permitem manter um histórico das alterações estruturais do banco de dados e garantir a consistência entre diferentes ambientes.

## ⚙️ Como executar o projeto

### Pré-requisitos

- Java 21
- PostgreSQL
- Git

### 1. Clone o repositório

```bash
git clone https://github.com/4-lan/estoque-papelaria-api.git
```

```bash
cd estoque-papelaria-api
```

### 2. Crie o banco de dados

```sql
CREATE DATABASE papelaria_db;
```

### 3. Configure as variáveis de ambiente

Utilize o arquivo `.env.example` como referência.

| Variável | Descrição |
|---|---|
| DB_URL | URL de conexão com o PostgreSQL |
| DB_USERNAME | Usuário do banco de dados |
| DB_PASSWORD | Senha do banco de dados |
| ADMIN_USERNAME | Usuário administrador inicial |
| ADMIN_PASSWORD | Senha do administrador inicial |
| JWT_SECRET | Chave secreta utilizada na assinatura dos tokens |

As variáveis devem ser configuradas no ambiente de execução ou na configuração de execução da IDE.

O Spring Boot não carrega automaticamente o arquivo `.env`.

### 4. Execute a aplicação

No Windows:

```bash
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS:

```bash
./mvnw spring-boot:run
```

A aplicação estará disponível em:

```text
http://localhost:8080
```

## 🚧 Status do projeto

O projeto encontra-se em desenvolvimento ativo, com foco na utilização em um estabelecimento comercial real.

### Funcionalidades implementadas

- [x] Gerenciamento de produtos
- [x] Gerenciamento de categorias
- [x] Controle de estoque
- [x] Movimentações de entrada e saída
- [x] Ajuste de estoque
- [x] Dashboard gerencial
- [x] Gerenciamento de usuários
- [x] Autenticação JWT
- [x] Controle de permissões
- [x] Tratamento global de exceções
- [x] Versionamento do banco com Flyway

### Em desenvolvimento

- [ ] Gerenciamento de vendas
- [ ] Registro de itens vendidos
- [ ] Registro de formas de pagamento
- [ ] Baixa automática de estoque através de vendas
- [ ] Cancelamento de vendas

### Melhorias futuras

- [ ] Relatórios de vendas
- [ ] Gerenciamento de fornecedores
- [ ] Leitura de códigos de barras
- [ ] Documentação com Swagger/OpenAPI
- [ ] Testes unitários e de integração
- [ ] Containerização com Docker
- [ ] Interface web
- [ ] Deploy em ambiente de produção
- [ ] Notificações via WhatsApp
- [ ] Rotina automatizada de backup

## 💡 Motivação

Mais do que um projeto de estudo, esta aplicação representa a oportunidade de aplicar conhecimentos de desenvolvimento back-end na resolução de problemas reais de um pequeno negócio.

O desenvolvimento busca transformar necessidades comerciais em soluções tecnológicas, utilizando boas práticas de engenharia de software, segurança e modelagem de dados.

## 👨‍💻 Autor

**Alan Silva**

Estudante de Análise e Desenvolvimento de Sistemas e desenvolvedor com foco em Java e Spring Boot.

[![GitHub](https://img.shields.io/badge/GitHub-4--lan-181717?style=for-the-badge&logo=github)](https://github.com/4-lan)
