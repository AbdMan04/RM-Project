/* UniReserve - small progressive enhancements. Every page also works without JavaScript;
   the server re-validates everything. */
(function () {
    "use strict";

    // ------------------------------------------------ faculty -> department selects
    document.querySelectorAll("[data-faculty-select]").forEach(function (facultySelect) {
        var departmentSelect = document.getElementById(facultySelect.dataset.departmentTarget);
        if (!departmentSelect) { return; }
        function sync(resetIfHidden) {
            var faculty = facultySelect.value;
            Array.prototype.forEach.call(departmentSelect.options, function (opt) {
                var belongs = !opt.dataset.faculty || !faculty || opt.dataset.faculty === faculty;
                opt.hidden = !belongs;
                opt.disabled = !belongs;
            });
            var selected = departmentSelect.options[departmentSelect.selectedIndex];
            if (resetIfHidden && selected && selected.disabled) { departmentSelect.value = ""; }
        }
        // choosing a department first also selects its faculty
        departmentSelect.addEventListener("change", function () {
            var opt = departmentSelect.options[departmentSelect.selectedIndex];
            if (opt && opt.dataset.faculty && facultySelect.value !== opt.dataset.faculty) {
                facultySelect.value = opt.dataset.faculty;
                sync(false);
            }
        });
        facultySelect.addEventListener("change", function () { sync(true); });
        sync(false);
    });

    // ------------------------------------------------ the day rail
    function minutes(hhmm) {
        if (!hhmm) { return null; }
        var p = hhmm.split(":");
        return parseInt(p[0], 10) * 60 + parseInt(p[1], 10);
    }
    function pad(n) { return (n < 10 ? "0" : "") + n; }
    function label(m) { return pad(Math.floor(m / 60)) + ":" + pad(m % 60); }

    document.querySelectorAll(".rail[data-open]").forEach(function (rail) {
        var open = minutes(rail.dataset.open);
        var close = minutes(rail.dataset.close);
        var total = close - open;
        if (!(total > 0)) { return; }
        var day = rail.dataset.date; // yyyy-MM-dd

        rail.style.setProperty("--hour-width", (60 / total * 100) + "%");
        rail.style.backgroundPosition = (-(open % 60) / total * 100) + "% 0";

        function place(el, start, end) {
            var s = Math.max(start, open), e = Math.min(end, close);
            if (e <= s) { el.hidden = true; return false; }
            el.hidden = false;
            el.style.left = ((s - open) / total * 100) + "%";
            el.style.width = ((e - s) / total * 100) + "%";
            return true;
        }

        var taken = [];
        rail.querySelectorAll(".rail-block[data-start]").forEach(function (block) {
            var s = minutes(block.dataset.start), e = minutes(block.dataset.end);
            if (place(block, s, e)) { taken.push([s, e]); }
        });
        // maintenance windows may span several days: clip them to this day
        rail.querySelectorAll(".rail-block[data-start-dt]").forEach(function (block) {
            var sd = block.dataset.startDt, ed = block.dataset.endDt;
            var s = sd.slice(0, 10) < day ? 0 : (sd.slice(0, 10) > day ? 24 * 60 : minutes(sd.slice(11, 16)));
            var e = ed.slice(0, 10) > day ? 24 * 60 : (ed.slice(0, 10) < day ? 0 : minutes(ed.slice(11, 16)));
            if (place(block, s, e)) { taken.push([s, e]); }
        });

        // hour labels under the rail
        var scale = document.querySelector('[data-rail-scale="' + rail.id + '"]');
        if (scale) {
            scale.innerHTML = "";
            // pick an hour step so that labels (~56px each) never collide
            var maxLabels = Math.max(2, Math.floor((rail.clientWidth || 360) / 56));
            var step = [60, 120, 180, 240, 360].find(function (s) { return total / s + 1 <= maxLabels; }) || 360;
            var first = Math.ceil(open / step) * step;
            scale.style.position = "relative";
            scale.style.height = "1rem";
            for (var m = first; m <= close; m += step) {
                var tick = document.createElement("span");
                tick.textContent = label(m);
                tick.style.position = "absolute";
                tick.style.left = ((m - open) / total * 100) + "%";
                tick.style.transform = m === open ? "none" : (m >= close ? "translateX(-100%)" : "translateX(-50%)");
                scale.appendChild(tick);
            }
        }

        // red "now" line on today's rail
        var now = new Date();
        var today = now.getFullYear() + "-" + pad(now.getMonth() + 1) + "-" + pad(now.getDate());
        if (day === today) {
            var nowMin = now.getHours() * 60 + now.getMinutes();
            if (nowMin > open && nowMin < close) {
                var line = document.createElement("div");
                line.className = "rail-now";
                line.title = "Now";
                line.style.left = ((nowMin - open) / total * 100) + "%";
                rail.appendChild(line);
            }
        }

        // live preview of the slot being requested
        var startInput = document.getElementById(rail.dataset.startInput || "");
        var endInput = document.getElementById(rail.dataset.endInput || "");
        var hint = document.getElementById(rail.dataset.hint || "");
        if (!startInput || !endInput) { return; }
        var selection = document.createElement("div");
        selection.className = "rail-block rail-selection";
        selection.innerHTML = "<span>Your request</span>";
        selection.hidden = true;
        rail.appendChild(selection);

        function update() {
            var s = minutes(startInput.value), e = minutes(endInput.value);
            selection.classList.remove("is-conflict");
            if (hint) { hint.className = "slot-hint"; hint.textContent = ""; }
            if (s === null || e === null || e <= s) { selection.hidden = true; return; }
            place(selection, s, e);
            selection.firstChild.textContent = label(s) + "–" + label(e);
            var outside = s < open || e > close;
            var clash = taken.some(function (t) { return s < t[1] && e > t[0]; });
            if (outside || clash) {
                selection.classList.add("is-conflict");
                if (hint) {
                    hint.className = "slot-hint is-conflict";
                    hint.textContent = outside
                        ? "Outside the operating hours (" + label(open) + " – " + label(close) + ")."
                        : "This time overlaps a reservation or maintenance window.";
                }
            } else if (hint) {
                hint.className = "slot-hint is-ok";
                hint.textContent = label(s) + " – " + label(e) + " looks free. The system confirms it when you submit.";
            }
        }
        startInput.addEventListener("input", update);
        endInput.addEventListener("input", update);
        update();
    });

    // changing the date reloads the page with that day's taken slots
    document.querySelectorAll("[data-reload-date]").forEach(function (input) {
        input.addEventListener("change", function () {
            if (!input.value) { return; }
            var url = new URL(window.location.href);
            url.searchParams.set("date", input.value);
            ["start", "end", "purpose"].forEach(function (name) {
                var field = input.form && input.form.elements[name];
                if (field && field.value) { url.searchParams.set(name, field.value); }
            });
            url.hash = "book";
            window.location.assign(url.toString());
        });
    });

    // ------------------------------------------------ image upload: 5 MB check + preview
    document.querySelectorAll("input[type=file][data-max-bytes]").forEach(function (input) {
        var max = parseInt(input.dataset.maxBytes, 10);
        var feedback = document.getElementById(input.dataset.feedback || "");
        var preview = document.getElementById(input.dataset.preview || "");
        input.addEventListener("change", function () {
            input.setCustomValidity("");
            if (feedback) { feedback.textContent = ""; }
            var file = input.files && input.files[0];
            if (!file) { return; }
            if (file.size > max) {
                var msg = "This image is " + (file.size / 1048576).toFixed(1) + " MB. The maximum size is 5 MB.";
                input.setCustomValidity(msg);
                if (feedback) { feedback.textContent = msg; }
                input.reportValidity();
                return;
            }
            if (!/^image\/(jpeg|png|gif)$/.test(file.type)) {
                input.setCustomValidity("Choose a JPG, PNG or GIF image.");
                input.reportValidity();
                return;
            }
            if (preview) {
                preview.src = URL.createObjectURL(file);
                preview.hidden = false;
            }
        });
    });

    // ------------------------------------------------ confirmations
    document.addEventListener("submit", function (event) {
        var form = event.target;
        if (form.dataset.confirm && !window.confirm(form.dataset.confirm)) {
            event.preventDefault();
        }
    });

    // ------------------------------------------------ reason dialog (reject / cancel)
    var reasonModal = document.getElementById("reasonModal");
    if (reasonModal) {
        reasonModal.addEventListener("show.bs.modal", function (event) {
            var button = event.relatedTarget;
            var form = reasonModal.querySelector("form");
            form.setAttribute("action", button.dataset.action);
            form.elements.namedItem("id").value = button.dataset.id;
            reasonModal.querySelector(".modal-title").textContent = button.dataset.title;
            reasonModal.querySelector("[data-reason-label]").textContent = button.dataset.label || "Reason";
            var submit = reasonModal.querySelector("[type=submit]");
            submit.textContent = button.dataset.submit || "Confirm";
            var reason = form.elements.namedItem("reason");
            reason.value = "";
            reason.required = button.dataset.required !== "false";
        });
        reasonModal.addEventListener("shown.bs.modal", function () {
            reasonModal.querySelector("textarea").focus();
        });
    }
})();
