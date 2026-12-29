import sys
root = sys.argv[1] if len(sys.argv) > 1 else '.'

def edit(rel, pairs):
    path = root + '/' + rel
    s = open(path, encoding='utf-8').read()
    for old, new in pairs:
        if old not in s:
            print('MISSING', rel, repr(old[:60]))
        s = s.replace(old, new)
    open(path, 'w', encoding='utf-8').write(s)

edit('src/views/teams/TeamsView.vue', [
    ("&__badge {\n    width: 44px;\n    height: 44px;\n    display: grid;\n    place-items: center;\n    border-radius: 14px;\n    font-size: 20px;\n    font-weight: 900;\n    background: var(--rtc-sun-soft);\n    color: #7a5800;\n\n    &--1 {\n      background: var(--rtc-coral-soft);\n      color: #b3472f;\n    }\n    &--2 {\n      background: var(--rtc-primary-soft);\n      color: var(--rtc-primary);\n    }\n    &--3 {\n      background: var(--rtc-olive-soft);\n      color: #1d7a63;\n    }\n  }",
     "&__badge {\n    width: 36px;\n    height: 36px;\n    display: grid;\n    place-items: center;\n    border-radius: 0;\n    font-family: var(--rtc-font-mono);\n    font-size: 16px;\n    font-weight: 900;\n    border: 1px solid var(--rtc-cyan);\n    background: var(--rtc-cyan-dim);\n    color: var(--rtc-cyan);\n  }"),
    ("&--current {\n    border-color: var(--rtc-primary);\n    box-shadow: 0 0 0 1px var(--rtc-primary);\n  }",
     "&--current {\n    border-color: var(--rtc-cyan);\n    box-shadow: 0 0 8px rgba(0, 180, 216, 0.2);\n  }"),
    ("&__current {\n    padding: 0 10px;\n    line-height: 22px;\n    font-size: 12px;\n    font-weight: 800;\n    border-radius: var(--rtc-radius-pill);\n    background: var(--rtc-primary);\n    color: #fff;\n  }",
     "&__current {\n    padding: 0 8px;\n    line-height: 20px;\n    font-family: var(--rtc-font-mono);\n    font-size: 10px;\n    font-weight: 700;\n    letter-spacing: 0.08em;\n    text-transform: uppercase;\n    border-radius: 0;\n    border: 1px solid var(--rtc-cyan);\n    color: var(--rtc-cyan);\n    background: var(--rtc-cyan-dim);\n  }"),
    ("      <h2>我的团队</h2>", "      <h2>我的团队 // TEAMS</h2>"),
    ("h3 {\n    font-size: 20px;\n    word-break: break-all;\n  }",
     "h3 {\n    font-family: var(--rtc-font-mono);\n    font-size: 15px;\n    letter-spacing: 0.04em;\n    word-break: break-all;\n    color: var(--rtc-cyan);\n  }"),
])

edit('src/views/teams/ProjectsView.vue', [
    ("h3 {\n    font-size: 19px;\n    word-break: break-all;\n  }",
     "h3 {\n    font-family: var(--rtc-font-mono);\n    font-size: 15px;\n    letter-spacing: 0.04em;\n    word-break: break-all;\n    color: var(--rtc-cyan);\n  }"),
    ("&__desc {\n    margin: 0;\n    min-height: 3.3em;\n    color: var(--rtc-ink-2);",
     "&__desc {\n    margin: 0;\n    min-height: 2.8em;\n    font-size: 12px;\n    color: var(--rtc-text-dim);"),
    ("{{ project.description || '暂无描述' }}", "{{ project.description || '——' }}"),
    # progress bar
    ("background: repeating-linear-gradient(-45deg, #f7c948 0 7px, #f2b91f 7px 14px);\n    }\n\n    &--done i {\n      background: var(--rtc-olive);\n    }\n  }",
     "background: var(--rtc-cyan);\n    }\n\n    &--done i {\n      background: var(--rtc-olive);\n    }\n  }"),
    ("height: 10px;\n    border-radius: var(--rtc-radius-pill);\n    background: var(--rtc-paper-2);",
     "height: 4px;\n    border-radius: 0;\n    background: rgba(0, 180, 216, 0.1);"),
    ("      border-radius: var(--rtc-radius-pill);\n      background: repeating-linear-gradient",
     "      border-radius: 0;\n      background: var(--rtc-cyan);\n    }\n\n    &--done-PLACEHOLDER {\n      background: repeating-linear-gradient"),
])

edit('src/views/tasks/ProjectTasksView.vue', [
    (".title {\n  font-weight: 800;\n}",
     ".title {\n  font-family: var(--rtc-font-mono);\n  font-weight: 700;\n  color: var(--rtc-text);\n  letter-spacing: 0.02em;\n}"),
    (".desc {\n  margin: 2px 0 0;\n  font-size: 12px;\n  color: var(--rtc-steel);",
     ".desc {\n  margin: 2px 0 0;\n  font-size: 11px;\n  color: var(--rtc-text-dim);"),
    ("← 项目列表", "← PROJECTS"),
    ("{{ project.done }}/{{ project.total }} 个任务已完成",
     "{{ project.done }} / {{ project.total }} DONE"),
    # progress bar
    ("height: 8px;\n    border-radius: var(--rtc-radius-pill);\n    background: var(--rtc-paper-2);",
     "height: 3px;\n    border-radius: 0;\n    background: rgba(0, 180, 216, 0.12);"),
    ("      border-radius: var(--rtc-radius-pill);\n      background: repeating-linear-gradient(-45deg, #f7c948 0 7px, #f2b91f 7px 14px);\n    }\n\n    &--done i {\n      background: var(--rtc-olive);",
     "      background: var(--rtc-cyan);\n    }\n\n    &--done i {\n      background: var(--rtc-olive);"),
])

edit('src/views/tasks/MyTasksView.vue', [
    (".title {\n  font-weight: 800;\n}", ".title {\n  font-family: var(--rtc-font-mono);\n  font-weight: 700;\n  letter-spacing: 0.02em;\n}"),
    ("共 {{ total }} 个任务", "TOTAL  {{ total }}"),
    (".desc,\n.team {\n  margin: 2px 0 0;\n  font-size: 12px;\n  color: var(--rtc-steel);",
     ".desc,\n.team {\n  margin: 2px 0 0;\n  font-size: 11px;\n  font-family: var(--rtc-font-mono);\n  color: var(--rtc-text-dim);"),
])

print('done')
