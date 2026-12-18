package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.config.UsuarioDetails;
import br.com.papelaria.estoque.dto.request.*;
import br.com.papelaria.estoque.dto.response.ItemVendaResponseDto;
import br.com.papelaria.estoque.dto.response.PagamentoVendaResponseDto;
import br.com.papelaria.estoque.dto.response.VendaRegistroResultadoDto;
import br.com.papelaria.estoque.dto.response.VendaResponseDto;
import br.com.papelaria.estoque.entity.*;
import br.com.papelaria.estoque.entity.enums.FormaPagamento;
import br.com.papelaria.estoque.entity.enums.PerfilUsuario;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.entity.enums.TipoMovimentacao;
import br.com.papelaria.estoque.exception.ConflictException;
import br.com.papelaria.estoque.exception.ProdutoNotFoundException;
import br.com.papelaria.estoque.exception.UsuarioNotFoundException;
import br.com.papelaria.estoque.exception.VendaNotFoundException;
import br.com.papelaria.estoque.repository.ProdutoRepository;
import br.com.papelaria.estoque.repository.UsuarioRepository;
import br.com.papelaria.estoque.repository.VendaIdempotenciaRepository;
import br.com.papelaria.estoque.repository.VendaRepository;
import br.com.papelaria.estoque.repository.specification.VendaSpecification;
import br.com.papelaria.estoque.util.VendaIdempotenciaUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class VendaService {

    private static final BigDecimal VALOR_MONETARIO_MAXIMO =
            new BigDecimal("9999999999.99");

    private final VendaRepository vendaRepository;
    private final ProdutoRepository produtoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimentacaoEstoqueService movimentacaoEstoqueService;
    private final VendaIdempotenciaRepository vendaIdempotenciaRepository;

    private Usuario buscarUsuarioAutenticado() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Usuário não autenticado."
            );
        }

        if (!(authentication.getPrincipal() instanceof UsuarioDetails usuarioDetails)) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Usuário autenticado inválido."
            );
        }

        return usuarioRepository.findById(usuarioDetails.getId())
                .orElseThrow(() -> new UsuarioNotFoundException(
                        "Usuário autenticado não encontrado."
                ));
    }

    private VendaRegistroResultadoDto recuperarVendaIdempotente(
            Venda venda,
            Usuario usuario,
            String hashRequisicao
    ) {

        if (!Objects.equals(
                venda.getUsuario().getId(),
                usuario.getId()
        )) {
            throw new ConflictException(
                    "A chave de idempotência já está em utilização."
            );
        }

        if (!Objects.equals(
                venda.getHashRequisicao(),
                hashRequisicao
        )) {
            throw new ConflictException(
                    "A chave de idempotência já foi utilizada "
                            + "com dados diferentes."
            );
        }

        return VendaRegistroResultadoDto.recuperada(
                converterParaResponse(venda)
        );
    }

    private Map<Long, Integer> agruparItens(
            List<ItemVendaRequestDto> itens) {

        Map<Long, Integer> itensAgrupados = new TreeMap<>();

        for (ItemVendaRequestDto item : itens) {

            try {
                itensAgrupados.merge(
                        item.produtoId(),
                        item.quantidade(),
                        Math::addExact
                );
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException(
                        "Quantidade excede o limite permitido para o produto de id: "
                                + item.produtoId()
                );
            }
        }

        return itensAgrupados;
    }

    private Map<Long, Produto> buscarEValidarProdutos(
            Map<Long, Integer> itensAgrupados) {

        Map<Long, Produto> produtos = new LinkedHashMap<>();

        for (Map.Entry<Long, Integer> item : itensAgrupados.entrySet()) {

            Long produtoId = item.getKey();
            Integer quantidade = item.getValue();

            Produto produto = produtoRepository.findByIdForUpdate(produtoId)
                    .orElseThrow(() -> new ProdutoNotFoundException(
                            "Produto com o id: " + produtoId + " não encontrado."
                    ));

            if (!Boolean.TRUE.equals(produto.getAtivo())) {
                throw new IllegalArgumentException(
                        "O produto " + produto.getNome() + " está inativo."
                );
            }

            if (produto.getQuantidadeEstoque() < quantidade) {
                throw new IllegalArgumentException(
                        "Estoque insuficiente para o produto: "
                                + produto.getNome()
                                + ". Quantidade disponível: "
                                + produto.getQuantidadeEstoque()
                                + ". Quantidade solicitada: "
                                + quantidade
                );
            }

            produtos.put(produtoId, produto);
        }

        return produtos;
    }

    private void validarLimiteMonetario(
            BigDecimal valor,
            String campo) {

        if (valor == null
                || valor.signum() < 0
                || valor.compareTo(VALOR_MONETARIO_MAXIMO) > 0
                || valor.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Valor monetário inválido para o campo: " + campo
            );
        }
    }

    private List<ItemVenda> construirItensVenda(
            Venda venda,
            Map<Long, Integer> itensAgrupados,
            Map<Long, Produto> produtos) {

        List<ItemVenda> itensVenda = new ArrayList<>();

        for (Map.Entry<Long, Integer> item : itensAgrupados.entrySet()) {

            Long produtoId = item.getKey();
            Integer quantidade = item.getValue();

            Produto produto = produtos.get(produtoId);

            BigDecimal precoUnitario = produto.getPrecoVenda();
            BigDecimal precoCustoUnitario = produto.getPrecoCusto();

            validarLimiteMonetario(
                    precoUnitario,
                    "Preço unitário"
            );

            validarLimiteMonetario(
                    precoCustoUnitario,
                    "Preço de custo unitário"
            );

            BigDecimal subtotal = precoUnitario
                    .multiply(BigDecimal.valueOf(quantidade));

            validarLimiteMonetario(
                    subtotal,
                    "Subtotal do item"
            );

            ItemVenda itemVenda = ItemVenda.builder()
                    .venda(venda)
                    .produto(produto)
                    .quantidade(quantidade)
                    .precoUnitario(precoUnitario)
                    .precoCustoUnitario(precoCustoUnitario)
                    .subtotal(subtotal)
                    .build();

            itensVenda.add(itemVenda);
        }

        return itensVenda;
    }

    private BigDecimal calcularSubtotal(List<ItemVenda> itens) {

        return itens.stream()
                .map(ItemVenda::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal validarDesconto(
            BigDecimal desconto,
            BigDecimal subtotal,
            Usuario usuario) {

        if (desconto == null) {
            desconto = BigDecimal.ZERO;
        }

        if (desconto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "O desconto não pode ser negativo."
            );
        }

        if (desconto.compareTo(BigDecimal.ZERO) > 0
                && usuario.getPerfil() != PerfilUsuario.ADMIN) {

            throw new AccessDeniedException(
                    "Somente administradores podem conceder descontos."
            );
        }

        if (desconto.compareTo(subtotal) >= 0) {
            throw new IllegalArgumentException(
                    "O desconto deve ser inferior ao subtotal da venda."
            );
        }

        validarLimiteMonetario(desconto, "Desconto");

        return desconto;
    }

    private BigDecimal validarPagamentos(
            List<PagamentoVendaRequestDto> pagamentos,
            BigDecimal valorTotal) {

        BigDecimal totalPago = BigDecimal.ZERO;
        BigDecimal totalPagoEmDinheiro = BigDecimal.ZERO;

        for (PagamentoVendaRequestDto pagamento : pagamentos) {

            validarLimiteMonetario(pagamento.valor(), "pagamento");

            if (pagamento.valor().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "O valor do pagamento deve ser maior que zero."
                );
            }

            totalPago = totalPago.add(pagamento.valor());

            if (pagamento.formaPagamento() == FormaPagamento.DINHEIRO) {
                totalPagoEmDinheiro = totalPagoEmDinheiro.add(
                        pagamento.valor()
                );
            }
        }

        validarLimiteMonetario(totalPago, "valor recebido");

        if (totalPago.compareTo(valorTotal) < 0) {
            throw new IllegalArgumentException(
                    "Pagamento insuficiente. Valor esperado: "
                            + valorTotal
                            + ". Valor informado: "
                            + totalPago
            );
        }

        BigDecimal troco = totalPago.subtract(valorTotal);

        if (troco.compareTo(totalPagoEmDinheiro) > 0) {
            throw new IllegalArgumentException(
                    "O troco não pode ser superior ao valor recebido em dinheiro."
            );
        }

        return troco;
    }

    private List<PagamentoVenda> construirPagamentosVenda(
            Venda venda,
            List<PagamentoVendaRequestDto> pagamentos) {

        List<PagamentoVenda> pagamentosVenda = new ArrayList<>();

        for (PagamentoVendaRequestDto pagamento : pagamentos) {

            PagamentoVenda pagamentoVenda = PagamentoVenda.builder()
                    .venda(venda)
                    .formaPagamento(pagamento.formaPagamento())
                    .valor(pagamento.valor())
                    .build();

            pagamentosVenda.add(pagamentoVenda);
        }

        return pagamentosVenda;
    }

    private void baixarEstoque(Venda venda) {

        for (ItemVenda item : venda.getItens()) {

            MovimentacaoRequestDto movimentacao =
                    new MovimentacaoRequestDto(
                            item.getProduto().getId(),
                            TipoMovimentacao.SAIDA,
                            item.getQuantidade(),
                            "Saída referente à venda #" + venda.getId()
                    );

            movimentacaoEstoqueService.registrarMovimentacao(
                    movimentacao
            );
        }
    }

    private ItemVendaResponseDto converterItemParaResponse(
            ItemVenda item) {

        return new ItemVendaResponseDto(
                item.getId(),
                item.getProduto().getId(),
                item.getProduto().getNome(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getSubtotal()
        );
    }

    private PagamentoVendaResponseDto converterPagamentoParaResponse(
            PagamentoVenda pagamento) {

        return new PagamentoVendaResponseDto(
                pagamento.getId(),
                pagamento.getFormaPagamento(),
                pagamento.getValor()
        );
    }

    private VendaResponseDto converterParaResponse(Venda venda) {

        List<ItemVendaResponseDto> itens = venda.getItens()
                .stream()
                .map(this::converterItemParaResponse)
                .toList();

        List<PagamentoVendaResponseDto> pagamentos = venda.getPagamentos()
                .stream()
                .map(this::converterPagamentoParaResponse)
                .toList();

        return new VendaResponseDto(
                venda.getId(),
                venda.getUsuario().getId(),
                venda.getUsuario().getNome(),
                venda.getDataHora(),
                venda.getValorSubtotal(),
                venda.getDesconto(),
                venda.getValorTotal(),
                venda.getValorRecebido(),
                venda.getTroco(),
                venda.getStatus(),
                venda.getDataHoraCancelamento(),
                venda.getMotivoCancelamento(),
                venda.getCanceladoPor() != null
                        ? venda.getCanceladoPor().getId()
                        : null,
                itens,
                pagamentos
        );
    }

    private void estornarItensVenda(Venda venda) {

        venda.getItens().stream()
                .sorted(Comparator.comparing(
                        item -> item.getProduto().getId()
                ))
                .forEach(item ->
                        movimentacaoEstoqueService.estornarEstoqueVenda(
                                item.getProduto().getId(),
                                item.getQuantidade(),
                                venda.getId()
                        )
                );
    }

    @Transactional(readOnly = true)
    public Page<VendaResponseDto> listarVendasPorUsuario(
            Long usuarioId,
            Pageable pageable
    ) {
        if (!usuarioRepository.existsById(usuarioId)) {
            throw new UsuarioNotFoundException(
                    "Usuário com o id: " + usuarioId + " não encontrado."
            );
        }

        return vendaRepository.findByUsuarioId(usuarioId, pageable)
                .map(this::converterParaResponse);
    }

    @Transactional(readOnly = true)
    public Page<VendaResponseDto> listarVendasPorPeriodo(
            LocalDate dataInicial,
            LocalDate dataFinal,
            Pageable pageable
    ) {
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

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        return vendaRepository
                .findByDataHoraGreaterThanEqualAndDataHoraLessThan(
                        inicio, fim, pageable
                )
                .map(this::converterParaResponse);
    }

    @Transactional(readOnly = true)
    public Page<VendaResponseDto> listarVendas(Pageable pageable) {
        return vendaRepository.findAll(pageable)
                .map(this::converterParaResponse);
    }

    @Transactional(readOnly = true)
    public Page<VendaResponseDto> listarVendasComFiltros(
            LocalDate dataInicial,
            LocalDate dataFinal,
            Long usuarioId,
            StatusVenda status,
            Pageable pageable
    ) {

        if (dataInicial != null
                && dataFinal != null
                && dataInicial.isAfter(dataFinal)) {

            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        if (usuarioId != null) {

            if (usuarioId <= 0) {
                throw new IllegalArgumentException(
                        "O ID do usuário deve ser maior que zero."
                );
            }

            if (!usuarioRepository.existsById(usuarioId)) {
                throw new UsuarioNotFoundException(
                        "Usuário com o id: "
                                + usuarioId
                                + " não encontrado."
                );
            }
        }

        LocalDateTime inicio = dataInicial != null
                ? dataInicial.atStartOfDay()
                : null;

        LocalDateTime fim = dataFinal != null
                ? dataFinal.plusDays(1).atStartOfDay()
                : null;

        Specification<Venda> specification =
                VendaSpecification.comDataInicial(inicio)
                        .and(VendaSpecification.comDataFinal(fim))
                        .and(VendaSpecification.comUsuario(usuarioId))
                        .and(VendaSpecification.comStatus(status));

        return vendaRepository
                .findAll(specification, pageable)
                .map(this::converterParaResponse);
    }

    @Transactional(readOnly = true)
    public VendaResponseDto buscarVendaPorId(Long id) {

        Venda venda = vendaRepository.findById(id)
                .orElseThrow(() -> new VendaNotFoundException(
                        "Venda com o id: " + id + " não encontrada."
                ));

        return converterParaResponse(venda);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public VendaRegistroResultadoDto registrarVenda(
            VendaRequestDto vendaRequestDto,
            String chaveIdempotencia
    ) {

        Usuario usuario = buscarUsuarioAutenticado();

        UUID chave = VendaIdempotenciaUtils.validarChave(
                chaveIdempotencia
        );

        String hashRequisicao =
                VendaIdempotenciaUtils.calcularHash(
                        vendaRequestDto
                );

        vendaIdempotenciaRepository.bloquearChave(chave);

        Optional<Venda> vendaExistente =
                vendaRepository.findByChaveIdempotencia(chave);

        if (vendaExistente.isPresent()) {
            return recuperarVendaIdempotente(
                    vendaExistente.get(),
                    usuario,
                    hashRequisicao
            );
        }

        Map<Long, Integer> itensAgrupados =
                agruparItens(vendaRequestDto.itens());

        Map<Long, Produto> produtos =
                buscarEValidarProdutos(itensAgrupados);

        Venda venda = Venda.builder()
                .usuario(usuario)
                .dataHora(LocalDateTime.now())
                .status(StatusVenda.CONCLUIDA)
                .chaveIdempotencia(chave)
                .hashRequisicao(hashRequisicao)
                .build();

        List<ItemVenda> itensVenda =
                construirItensVenda(venda, itensAgrupados, produtos);

        BigDecimal subtotal = calcularSubtotal(itensVenda);

        validarLimiteMonetario(
                subtotal,
                "Subtotal da venda"
        );

        BigDecimal desconto = validarDesconto(
                vendaRequestDto.desconto(),
                subtotal,
                usuario
        );

        BigDecimal valorTotal = subtotal.subtract(desconto);

        validarLimiteMonetario(
                valorTotal,
                "Valor total da venda"
        );

        venda.setItens(itensVenda);
        venda.setValorSubtotal(subtotal);
        venda.setDesconto(desconto);
        venda.setValorTotal(valorTotal);

        BigDecimal troco = validarPagamentos(
                vendaRequestDto.pagamentos(),
                valorTotal
        );

        BigDecimal valorRecebido = valorTotal.add(troco);

        venda.setValorRecebido(valorRecebido);
        venda.setTroco(troco);

        List<PagamentoVenda> pagamentosVenda =
                construirPagamentosVenda(
                        venda,
                        vendaRequestDto.pagamentos()
                );

        venda.setPagamentos(pagamentosVenda);

        Venda vendaSalva = vendaRepository.save(venda);

        baixarEstoque(vendaSalva);

        return VendaRegistroResultadoDto.criada(
                converterParaResponse(vendaSalva)
        );
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public VendaResponseDto cancelarVenda(
            Long id,
            CancelamentoVendaRequestDto dto) {

        Usuario usuario = buscarUsuarioAutenticado();

        Venda venda = vendaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new VendaNotFoundException(
                        "Venda com o id: " + id + " não encontrada."
                ));

        if (venda.getStatus() != StatusVenda.CONCLUIDA) {
            throw new IllegalArgumentException(
                    "Somente vendas concluídas podem ser canceladas."
            );
        }

        if (dto.motivo() == null || dto.motivo().isBlank()) {
            throw new IllegalArgumentException(
                    "O motivo do cancelamento é obrigatório."
            );
        }

        String motivo = dto.motivo().strip();

        if (motivo.length() > 255) {
            throw new IllegalArgumentException(
                    "O motivo deve possuir no máximo 255 caracteres."
            );
        }

        estornarItensVenda(venda);

        venda.setStatus(StatusVenda.CANCELADA);
        venda.setDataHoraCancelamento(LocalDateTime.now());
        venda.setMotivoCancelamento(motivo);
        venda.setCanceladoPor(usuario);

        Venda vendaCancelada = vendaRepository.save(venda);

        return converterParaResponse(vendaCancelada);
    }
}