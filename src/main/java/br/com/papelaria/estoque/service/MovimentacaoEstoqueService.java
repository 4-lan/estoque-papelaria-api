package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.request.MovimentacaoRequestDto;
import br.com.papelaria.estoque.dto.response.MovimentacaoResponseDto;
import br.com.papelaria.estoque.entity.MovimentacaoEstoque;
import br.com.papelaria.estoque.entity.Produto;
import br.com.papelaria.estoque.entity.enums.TipoMovimentacao;
import br.com.papelaria.estoque.exception.MovimentacaoNotFoundException;
import br.com.papelaria.estoque.exception.ProdutoNotFoundException;
import br.com.papelaria.estoque.repository.MovimentacaoEstoqueRepository;
import br.com.papelaria.estoque.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MovimentacaoEstoqueService {

    private final MovimentacaoEstoqueRepository movimentacaoEstoqueRepository;
    private final ProdutoRepository produtoRepository;

    private MovimentacaoResponseDto converterParaResponse(
            MovimentacaoEstoque movimentacao) {

        return new MovimentacaoResponseDto(
                movimentacao.getId(),
                movimentacao.getProduto().getId(),
                movimentacao.getProduto().getNome(),
                movimentacao.getTipoMovimentacao(),
                movimentacao.getQuantidade(),
                movimentacao.getDataHora(),
                movimentacao.getObservacao()
        );
    }


    @Transactional
    public MovimentacaoResponseDto registrarMovimentacao(
            MovimentacaoRequestDto dto) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        boolean isFuncionario = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_FUNCIONARIO"));

        if (isFuncionario &&
                dto.tipoMovimentacao() == TipoMovimentacao.ENTRADA) {
            throw new AccessDeniedException(
                    "Funcionários não podem registrar entradas de estoque."
            );
        }

        Produto produto = produtoRepository.findByIdForUpdate(dto.produtoId())
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto com o id: " + dto.produtoId() + " não encontrado."
                ));

        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            throw new IllegalArgumentException(
                    "Não é possível movimentar um produto inativo."
            );
        }

        if (dto.tipoMovimentacao() == TipoMovimentacao.ENTRADA) {

            try {

                produto.setQuantidadeEstoque(
                        Math.addExact(
                                produto.getQuantidadeEstoque(),
                                dto.quantidade()
                        )
                );

            } catch (ArithmeticException ex) {

                throw new IllegalArgumentException(
                        "A entrada excede o limite de estoque permitido."
                );
            }

        } else if (dto.tipoMovimentacao() == TipoMovimentacao.SAIDA) {

            if (produto.getQuantidadeEstoque() < dto.quantidade()) {
                throw new IllegalArgumentException(
                        "Estoque insuficiente. Quantidade disponível: "
                                + produto.getQuantidadeEstoque()
                );
            }

            produto.setQuantidadeEstoque(
                    produto.getQuantidadeEstoque() - dto.quantidade()
            );
        }

        produtoRepository.save(produto);

        MovimentacaoEstoque movimentacao = MovimentacaoEstoque.builder()
                .produto(produto)
                .tipoMovimentacao(dto.tipoMovimentacao())
                .quantidade(dto.quantidade())
                .dataHora(LocalDateTime.now())
                .observacao(dto.observacao())
                .build();

        MovimentacaoEstoque movimentacaoSalva =
                movimentacaoEstoqueRepository.save(movimentacao);

        return converterParaResponse(movimentacaoSalva);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    @PreAuthorize("hasRole('ADMIN')")
    public void estornarEstoqueVenda(
            Long produtoId,
            Integer quantidade,
            Long vendaId) {

        if (quantidade == null || quantidade <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade de estorno deve ser positiva."
            );
        }

        Produto produto = produtoRepository.findByIdForUpdate(produtoId)
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto com o id: " + produtoId + " não encontrado."
                ));

        try {
            produto.setQuantidadeEstoque(
                    Math.addExact(
                            produto.getQuantidadeEstoque(),
                            quantidade
                    )
            );
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "O estorno excede o limite de estoque permitido."
            );
        }

        produtoRepository.save(produto);

        MovimentacaoEstoque movimentacao = MovimentacaoEstoque.builder()
                .produto(produto)
                .tipoMovimentacao(TipoMovimentacao.ENTRADA)
                .quantidade(quantidade)
                .dataHora(LocalDateTime.now())
                .observacao("Estorno referente ao cancelamento da venda #" + vendaId)
                .build();

        movimentacaoEstoqueRepository.save(movimentacao);
    }


    @Transactional(readOnly = true)
    public List<MovimentacaoResponseDto> listarMovimentacoes() {

        return movimentacaoEstoqueRepository.findAll()
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MovimentacaoResponseDto buscarMovimentacaoPorId(Long id) {

        MovimentacaoEstoque movimentacao =
                movimentacaoEstoqueRepository.findById(id)
                        .orElseThrow(() -> new MovimentacaoNotFoundException(
                                "Movimentação com o id: " + id + " não encontrada."
                        ));

        return converterParaResponse(movimentacao);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponseDto> listarMovimentacoesPorProduto(Long produtoId) {

        if (!produtoRepository.existsById(produtoId)) {
            throw new ProdutoNotFoundException(
                    "Produto com o id: " + produtoId + " não encontrado."
            );
        }

        return movimentacaoEstoqueRepository
                .findByProdutoIdOrderByDataHoraDesc(produtoId)
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }


    @Transactional
    public MovimentacaoResponseDto ajustarEstoque(
            Long produtoId,
            Integer quantidadeContada,
            String observacao) {

        Produto produto = produtoRepository.findByIdForUpdate(produtoId)
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto com o id: " + produtoId + " não encontrado."
                ));

        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            throw new IllegalArgumentException(
                    "Não é possível ajustar o estoque de um produto inativo."
            );
        }

        if (quantidadeContada == null || quantidadeContada < 0) {
            throw new IllegalArgumentException(
                    "A quantidade contada não pode ser negativa ou nula."
            );
        }

        int diferenca = quantidadeContada - produto.getQuantidadeEstoque();

        if (diferenca == 0) {
            throw new IllegalArgumentException(
                    "O estoque já corresponde à quantidade contada."
            );
        }

        TipoMovimentacao tipo = diferenca > 0
                ? TipoMovimentacao.ENTRADA
                : TipoMovimentacao.SAIDA;

        produto.setQuantidadeEstoque(quantidadeContada);

        produtoRepository.save(produto);

        MovimentacaoEstoque movimentacao = MovimentacaoEstoque.builder()
                .produto(produto)
                .tipoMovimentacao(tipo)
                .quantidade(Math.abs(diferenca))
                .dataHora(LocalDateTime.now())
                .observacao(observacao)
                .build();

        MovimentacaoEstoque movimentacaoSalva =
                movimentacaoEstoqueRepository.save(movimentacao);

        return converterParaResponse(movimentacaoSalva);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponseDto> listarMovimentacoesPorPeriodo(
            LocalDateTime dataInicial,
            LocalDateTime dataFinal) {

        if (dataInicial == null || dataFinal == null) {
            throw new IllegalArgumentException(
                    "As datas inicial e final são obrigatórias."
            );
        }

        if (dataInicial.isAfter(dataFinal)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        return movimentacaoEstoqueRepository
                .findByDataHoraBetweenOrderByDataHoraDesc(dataInicial, dataFinal)
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }
}
