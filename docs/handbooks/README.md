# Selecting sections for the player guide

[Documentation home](../README.md) · [Task order](../USER_GUIDE.md#player-guide) · [Player edition settings](player-guide.toml)

The guide uses three inputs. **Markdown sections** describe the content,
the **existing task list** sets reading order and **one TOML file** selects
the audience and permitted link destinations.

## Mark a section

Put a `doc` comment immediately below the heading. An optional `relates`
comment follows it. For example, the [replay guide](../USER_GUIDE.md#play-and-pause)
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
exist in the [product specification](../SPECIFICATION.md#functional-specification). Use each ID once
per section. The [REPLAY-04 rule](../SPECIFICATION.md#replay)
is relevant to the instructions for pausing, the [timer](../DEVELOPMENT.md#cursor-and-timer)
and the [combined menu check](../OPERATIONS.md#check-replay-and-about).
The [verification table](../VERIFICATION.md#replay-checks)
already associates evidence with rule IDs.

An observation can depend on a rule without establishing a new requirement.
The [menu interruption](../VERIFICATION.md#menu-interruption) is marked
`kind=observation`. The accepted A2 behavior is specified by REPLAY-04. Keep decision IDs and
ticket numbers out of `relates`. Adding a relationship does not include
the section in any edition.

## Choose where it appears

1. Link the task from the [Player guide list](../USER_GUIDE.md#player-guide).
   The entry supplies its chapter, position and displayed title. The marker
   confirms that the section is a player task.
2. In [the player handbook](../USER_GUIDE.md#appendix), link reusable sections under
   `## Appendix` in reading order. For example, the [About troubleshooting
   table](../OPERATIONS.md#troubleshooting-about-nchess) serves both players and
   operators. Its position follows the Markdown links.
3. Use `link_only` for a published destination such as [package sources](../../README.md#sources-accompanying-desktop-packages).
   The chapter must contain a normal link. The setting allows that link
   without copying the target into the guide.
4. Leave the [installation diagnosis](../OPERATIONS.md#diagnose-the-installed-package)
   outside the selection. It is an operator procedure. A new link to an
   unselected documentation section needs review before the build succeeds.

Selection applies to sections in the root README and the documentation
directory. Ordinary external links and supporting files such as licenses
remain links. The Markdown outline controls the player edition. The internal edition also includes the full rule tables and implementation notes. Unmarked material
can stay in the repository until it is needed by an edition.

## Other readers

The [operations handbook](../OPERATIONS.md) and [developer handbook](../DEVELOPMENT.md)
contain their own chapters. Keep each ordered contents list in the same order as the text.
The [product specification](../SPECIFICATION.md) includes the architecture,
functional rules and open decisions. The [assessments](../VERIFICATION.md)
record current evidence and remaining limits.

[Settings](documentation.toml) and [edition bindings](editions.toml) support
validation and optional local HTML previews. They are unnecessary for reading
any handbook. Keep the approved destinations for links out of a preview in
the relevant binding. A destination can be linked without including its text.

## Maintaining a chapter

Write player tasks in [the player handbook](../USER_GUIDE.md), diagnostic
procedures in [operations](../OPERATIONS.md) and design notes in
[development](../DEVELOPMENT.md). Keep a single walkthrough per task.
Link to the appropriate heading from the contents and the capability index.
Update the rules, assessments and check mappings when behavior changes.
Keep optional preview settings in this folder.
