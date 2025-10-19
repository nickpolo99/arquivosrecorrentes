package com.ifsc.tarefas.services;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.ifsc.tarefas.model.Categoria;
import com.ifsc.tarefas.repository.CategoriaRepository;

@Controller
@RequestMapping("/categorias")
public class CategoriaService {
    
    private final CategoriaRepository repo;

    public CategoriaService(CategoriaRepository repo) {
        this.repo = repo;
    }

    @PostMapping
    public String criarNovaCategoria(@RequestParam String nome, @RequestParam(required = false) Long tarefaId, RedirectAttributes ra) {
        if (repo.existsByNome(nome)) {
            ra.addFlashAttribute("erro", "Categoria com este nome já existe!");
        } else {
            Categoria novaCategoria = new Categoria();
            novaCategoria.setNome(nome);
            repo.save(novaCategoria);
            ra.addFlashAttribute("sucesso", "Categoria criada com sucesso!");
        }

        if (tarefaId != null) {
            return "redirect:/templates/" + tarefaId + "/associar-categoria";
        }
        return "redirect:/templates/listar";
    }

    @GetMapping
    public ResponseEntity<List<Categoria>> listar() {
        java.util.List<Categoria> categorias = repo.findAll();
        return ResponseEntity.ok(categorias);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Categoria> buscar(@PathVariable Long id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Categoria> atualizar(@PathVariable Long id, @RequestBody Categoria dto) {
        if (!repo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        
        Categoria categoria = repo.findById(id).orElse(null);
        if (categoria == null ) {
            return ResponseEntity.badRequest().build();
        }
        
        categoria.setNome(dto.getNome());
        
        Categoria salvo = repo.save(categoria);
        return ResponseEntity.ok(salvo);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        
        Categoria categoria = repo.findById(id).orElse(null);
        if (categoria != null && !categoria.getTarefas().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}