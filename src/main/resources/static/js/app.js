document.addEventListener('DOMContentLoaded', function () {
    const profilDemo = document.getElementById('profil-demo');
    const champEmail = document.getElementById('email');

    if (profilDemo && champEmail) {
        profilDemo.addEventListener('change', function () {
            const optionChoisie = profilDemo.options[profilDemo.selectedIndex];
            if (optionChoisie && optionChoisie.dataset.email) {
                champEmail.value = optionChoisie.dataset.email;
            }
        });
    }

    document.querySelectorAll('[data-filtre-auto]').forEach(function (filtre) {
        filtre.addEventListener('change', function () {
            if (filtre.form) {
                filtre.form.submit();
            }
        });
    });

    function normaliserTexte(texte) {
        return texte.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
    }

    document.querySelectorAll('[data-recherche-eleve]').forEach(function (champ) {
        const select = document.querySelector(champ.dataset.rechercheEleve);
        const message = document.getElementById('aucun-eleve-trouve');
        if (!select) {
            return;
        }
        const options = Array.from(select.options).filter(function (option) {
            return option.value !== '';
        });

        champ.addEventListener('input', function () {
            const terme = normaliserTexte(champ.value.trim());
            let visibles = 0;
            options.forEach(function (option) {
                const correspond = terme === '' || normaliserTexte(option.textContent).includes(terme);
                option.hidden = !correspond;
                option.disabled = !correspond;
                if (correspond) {
                    visibles++;
                }
            });
            if (select.selectedOptions.length > 0 && select.selectedOptions[0].disabled) {
                select.value = '';
            }
            if (message) {
                message.hidden = !(terme !== '' && visibles === 0 && options.length > 0);
            }
        });
    });

    document.querySelectorAll('[data-recharge-annee]').forEach(function (annee) {
        annee.addEventListener('change', function () {
            const url = new URL(window.location.href);
            url.pathname = '/admin/inscriptions';
            url.search = annee.value ? '?annee=' + encodeURIComponent(annee.value) : '';
            window.location.assign(url.toString());
        });
    });

    const formulaireNotes = document.getElementById('formulaire-notes');
    if (formulaireNotes) {
        const champsNotes = Array.from(formulaireNotes.querySelectorAll('.champ-note'));
        const compteurNotes = document.getElementById('compteur-notes');
        let enregistrementEnCours = false;
        let navigationAutorisee = false;

        function analyserNote(texte) {
            const valeur = (texte || '').trim();
            if (valeur === '') {
                return { valide: true, vide: true };
            }
            if (!/^[0-9]{1,2}(?:[.,][0-9]{1,2})?$/.test(valeur)) {
                return { valide: false };
            }
            const nombre = Number(valeur.replace(',', '.'));
            if (!Number.isFinite(nombre) || nombre > 20) {
                return { valide: false };
            }
            return { valide: true, nombre: nombre };
        }

        function formaterMoyenne(somme, nombreDeNotes) {
            const moyenne = Math.round((somme / nombreDeNotes + Number.EPSILON) * 100) / 100;
            return moyenne.toFixed(2).replace(/0+$/, '').replace(/\.$/, '').replace('.', ',');
        }

        function estModifie() {
            return champsNotes.some(function (champ) {
                return champ.value !== champ.dataset.valeurInitiale;
            });
        }

        function mettreAJourCompteur() {
            let nombreDeNotes = 0;
            let somme = 0;
            champsNotes.forEach(function (champ) {
                const analyse = analyserNote(champ.value);
                if (analyse.valide && !analyse.vide) {
                    nombreDeNotes++;
                    somme += analyse.nombre;
                }
            });
            const moyenne = nombreDeNotes === 0 ? '–' : formaterMoyenne(somme, nombreDeNotes);
            const libelle = nombreDeNotes > 1 ? 'notes saisies' : 'note saisie';
            if (compteurNotes) {
                compteurNotes.textContent = nombreDeNotes + ' ' + libelle + ' sur ' + champsNotes.length
                    + ' · moyenne provisoire ' + moyenne;
            }
        }

        champsNotes.forEach(function (champ) {
            champ.addEventListener('input', mettreAJourCompteur);
        });

        formulaireNotes.querySelectorAll('[data-reload-notes]').forEach(function (select) {
            select.addEventListener('change', function () {
                if (estModifie()) {
                    const confirme = window.confirm(
                        "Des notes non enregistrées seront perdues si vous changez de sélection. Continuer ?");
                    if (!confirme) {
                        select.value = select.dataset.valeurInitiale;
                        return;
                    }
                }
                navigationAutorisee = true;
                const parametres = new URLSearchParams(window.location.search);
                parametres.set(select.dataset.param, select.value);
                if (select.dataset.param === 'classe') {
                    parametres.delete('matiere');
                    parametres.delete('evaluation');
                } else if (select.dataset.param === 'matiere') {
                    parametres.delete('evaluation');
                }
                window.location.assign(window.location.pathname + '?' + parametres.toString());
            });
        });

        formulaireNotes.addEventListener('submit', function (evenement) {
            if (enregistrementEnCours) {
                evenement.preventDefault();
                return;
            }
            const noteExistanteVidee = champsNotes.some(function (champ) {
                return champ.dataset.valeurInitiale.trim() !== '' && champ.value.trim() === '';
            });
            if (noteExistanteVidee) {
                const confirme = window.confirm(
                    "Des notes existantes ont été vidées : elles seront supprimées après enregistrement. Confirmer ?");
                if (!confirme) {
                    evenement.preventDefault();
                    return;
                }
            }
            enregistrementEnCours = true;
            navigationAutorisee = true;
        });

        window.addEventListener('beforeunload', function (evenement) {
            if (!navigationAutorisee && !enregistrementEnCours && estModifie()) {
                evenement.preventDefault();
                evenement.returnValue = '';
            }
        });
    }
});

window.addEventListener('load', function () {
    if (document.body && document.body.hasAttribute('data-impression-bulletin')) {
        window.print();
    }
});
