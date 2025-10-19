package com.ifsc.tarefas.services;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.ifsc.tarefas.model.Prioridade;
import com.ifsc.tarefas.model.Status;
import com.ifsc.tarefas.model.Tarefa;
import com.ifsc.tarefas.auth.RequestAuth;
import com.ifsc.tarefas.model.Categoria;
import com.ifsc.tarefas.model.TarefaRecorrente;
import com.ifsc.tarefas.repository.CategoriaRepository;
import com.ifsc.tarefas.repository.TarefaRepository;
import com.ifsc.tarefas.repository.TarefaRecorrenteRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/templates")
public class TemplateServices {
    private final TarefaRepository tarefaRepository;
    private final CategoriaRepository categoriaRepository;
    private final TarefaRecorrenteRepository tarefaRecorrenteRepository;

    public TemplateServices(TarefaRepository tarefaRepository, CategoriaRepository categoriaRepository, TarefaRecorrenteRepository tarefaRecorrenteRepository) {
        this.tarefaRepository = tarefaRepository;
        this.categoriaRepository = categoriaRepository;
        this.tarefaRecorrenteRepository = tarefaRecorrenteRepository;
    }

    @GetMapping("/listar")
    String listarTarefas(Model model, 
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) String responsavel, 
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) Prioridade prioridade, 
            HttpServletRequest req) {
        String user = RequestAuth.getUser(req);
        String role = RequestAuth.getRole(req);
            
        var tarefas = role.equals("ADMIN") ? 
            tarefaRepository.findAll() :
            tarefaRepository.findByResponsavel(user);

        if (titulo != null && !titulo.trim().isEmpty()) {
            tarefas = tarefas.stream().filter(t -> t.getTitulo().toLowerCase().contains(titulo.toLowerCase())).toList();
        }

        if (responsavel != null && !responsavel.trim().isEmpty()) {
            tarefas = tarefas.stream().filter(t -> t.getResponsavel().toLowerCase().contains(responsavel.toLowerCase()))
                    .toList();
        }

        if (status != null) {
            tarefas = tarefas.stream().filter(t -> t.getStatus() == status).collect(Collectors.toList());
        }

        if (prioridade != null) {
            tarefas = tarefas.stream().filter(t -> t.getPrioridade() == prioridade).collect(Collectors.toList());
        }

        model.addAttribute("tarefas", tarefas);
        model.addAttribute("listaPrioridade", Prioridade.values());
        model.addAttribute("listaStatus", Status.values());
        model.addAttribute("titulo", titulo);
        model.addAttribute("status", status);
        model.addAttribute("responsavel", responsavel);
        model.addAttribute("prioridade", prioridade);
        return "lista";
    }

    @GetMapping("/nova-tarefa")
    String novaTarefa(Model model, @RequestParam(required = false) String tituloRecorrente) {
        Tarefa tarefa = new Tarefa();
        if (tituloRecorrente != null && !tituloRecorrente.isBlank()) {
            tarefa.setTitulo(tituloRecorrente);
        }

        model.addAttribute("tarefa", tarefa);
        model.addAttribute("prioridades", Prioridade.values());
        model.addAttribute("listaStatus", Status.values());
        model.addAttribute("tarefasRecorrentes", tarefaRecorrenteRepository.findAll());
        return "tarefa";
    }

    @PostMapping("/salvar")
    String salvar(@Valid @ModelAttribute("tarefa") Tarefa tarefa, BindingResult br, Model model,
            RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("tarefa", tarefa);
            model.addAttribute("prioridades", Prioridade.values());
            model.addAttribute("listaStatus", Status.values());
            model.addAttribute("erros", "Erro ao salvar tarefa, preencha os campos corretamente.");
            return "tarefa";
        }
        ra.addFlashAttribute("sucesso", "Tarefa salva com sucesso!");
        tarefaRepository.save(tarefa);
        return "redirect:/templates/listar";
    }

    @PostMapping("/{id}/excluir")
    String excluir(@PathVariable Long id) {
        tarefaRepository.deleteById(id);
        return "redirect:/templates/listar";
    }

    @GetMapping("/{id}/editar")
    String editar(@PathVariable Long id, Model model) {
        var tarefa = tarefaRepository.findById(id).orElse(null);
        if (tarefa == null) {
            return "redirect:/templates/listar";
        }
        model.addAttribute("tarefa", tarefa);
        model.addAttribute("prioridades", Prioridade.values());
        model.addAttribute("listaStatus", Status.values());
        return "tarefa";
    }

    @GetMapping("/{tarefaId}/associar-categoria")
    String associarTarefaParaUmaCategoria(Model model, @PathVariable Long tarefaId) {
        List<Categoria> categorias = categoriaRepository.findAll();
        model.addAttribute("categorias", categorias);
        var tarefa = tarefaRepository.findById(tarefaId);
        model.addAttribute("tarefa", tarefa.get());
        return "gerenciar-categoria";
    }

    @PostMapping("/{tarefaId}/associar-categoria")
    String associarTarefaParaUmaCategoria(@PathVariable Long tarefaId, @RequestParam Long categoriaId, RedirectAttributes ra) {
        var tarefaOpt = tarefaRepository.findById(tarefaId);
        var categoriaOpt = categoriaRepository.findById(categoriaId);

        if (tarefaOpt.isEmpty() || categoriaOpt.isEmpty()) {
            ra.addFlashAttribute("erro", "Tarefa ou Categoria não encontrada!");
            return "redirect:/templates/listar";
        }

        Tarefa tarefa = tarefaOpt.get();
        Categoria categoria = categoriaOpt.get();
        
        tarefa.getCategorias().add(categoria);
        tarefaRepository.save(tarefa);

        ra.addFlashAttribute("sucesso", "Categoria associada com sucesso!");
        return "redirect:/templates/" + tarefaId + "/associar-categoria";
    }

    @GetMapping("/tarefas-recorrentes")
    String gerenciarTarefasRecorrentes(Model model) {
        model.addAttribute("tarefasRecorrentes", tarefaRecorrenteRepository.findAll());
        return "gerenciar-tarefas-recorrentes";
    }

    @PostMapping("/tarefas-recorrentes/salvar")
    String salvarTarefaRecorrente(@RequestParam String titulo, RedirectAttributes ra) {
        TarefaRecorrente tr = new TarefaRecorrente();
        tr.setTitulo(titulo);
        tarefaRecorrenteRepository.save(tr);
        ra.addFlashAttribute("sucesso", "Tarefa recorrente salva com sucesso!");
        return "redirect:/templates/tarefas-recorrentes";
    }
}