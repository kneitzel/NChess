# Selecting sections for the player guide

[Documentation home](../README.md) · [Task order](../README.md#player-guide) · [Player edition settings](player-guide.toml)

The guide uses three inputs. **Markdown sections** describe the content,
the **existing task list** sets reading order and **one TOML file** selects
the audience, appendix and links to other documentation.

## Mark a section

Put a `doc` comment immediately below the heading. An optional `relates`
comment follows it. For example, the [replay guide](../replay/guide.md#play-and-pause)
uses this markup.

```markdown
## Play and pause
<!-- doc: id=replay.play kind=task audience=player -->
<!-- relates: REPLAY-03 REPLAY-04 REPLAY-06 -->
```

Keep the fields in this order. The marker covers the text up to the next
heading, including a heading one level deeper as a boundary. The reader
never displays either comment.

| Field | Editing rule |
| --- | --- |
| `id` | Use a unique, stable name such as `replay.play`. Keep it when moving or renaming the section. Update ordinary Markdown links if a path or heading changes. |
| `kind` | Use `task` for a procedure in the main player guide. The appendix accepts `example`, `troubleshooting` and `reference`. Implementation, operator procedures and test evidence stay separate. |
| `audience` | List the readers who can use the whole section. Separate roles with commas and no spaces. Split the section if some steps require different access or expertise. |

## Connect a section to product rules

List the IDs of rules that a reviewer should check when this section or
the behavior it describes changes. Use one space between IDs. Each ID must
exist in a capability's **Functional specification** table. Use each ID once
per section. The [REPLAY-04 rule](../replay/README.md#functional-specification)
is relevant to the instructions for pausing, the [timer](../replay/implementation.md#cursor-and-timer)
and the [combined menu check](../replay/operations.md#check-replay-and-about).
The [verification table](../replay/operations.md#verification-by-rule)
already associates evidence with rule IDs.

An observation can depend on a rule without establishing a new requirement.
The [menu interruption](../replay/README.md#menu-interruption) is marked
`kind=observation`. A2 remains an open decision. Keep decision IDs and
ticket numbers out of `relates`. Adding a relationship does not include
the section in any edition.

## Choose where it appears

1. Link the task from the [Player guide list](../README.md#player-guide).
   The entry supplies its chapter, position and displayed title. The marker
   confirms that the section is a player task.
2. In [player-guide.toml](player-guide.toml), list reusable sections under
   `appendix` in reading order. For example, the [About troubleshooting
   table](../about/operations.md#troubleshooting) serves both players and
   operators. Its position in the player edition belongs to this file.
3. Use `link_only` for a published destination such as [package sources](../../README.md#sources-accompanying-desktop-packages).
   The chapter must contain a normal link. The setting allows that link
   without copying the target into the guide.
4. Leave the [installation diagnosis](../about/operations.md#diagnose-the-installed-package)
   outside the selection. It is an operator procedure. A new link to an
   unselected documentation section needs review before the build succeeds.

Selection applies to sections in the root README and the documentation
directory. Ordinary external links and supporting files such as licenses
remain links. The selection file controls the player edition. The internal edition also includes the full rule tables and implementation notes. Unmarked material
can stay in the repository until it is needed by an edition.

## Other readers

The [project settings](documentation.toml) enable six local previews.
[Edition settings](editions.toml) order the operator procedures and developer
notes by stable section ID. The operator starts with installation and recovery.
The developer can follow links to source files and implementation details.
Both have a package sources appendix. Use `link_only` for links to other marked
sections and `references` for exact file or heading destinations. Neither
copies the linked content.

The specification collects all three-column rule tables in chapter order.
Open product decisions remain visible. Use `specification.html#REPLAY-04` to
reach the replay rule. Open `coverage.html` separately to inspect the reviewed
outcomes and linked evidence tickets. The internal preview includes all Markdown
pages under this documentation directory and the project README.

