"""Рекурсивный спуск для языка 2 практической работы № 5, вариант 9."""

import argparse
from bisect import bisect_right
from collections.abc import Generator
from dataclasses import dataclass
from pathlib import Path
import re
import sys

IDENTIFIER = re.compile(r"[A-Za-z]{1,2}\Z")
NUMBERS = {
    "q": ("0123", "четверичной"),
    "o": ("01234567", "восьмеричной"),
    "x": ("0123456789abcdefABCDEF", "шестнадцатеричной"),
}
OPERATORS = "+-*/()="
OPERAND = "имя переменной, константа, «(», унарный «+» или «-»"


@dataclass(frozen=True)
class Token:
    kind: str
    text: str
    position: int  # Индекс в исходной строке, отсчитывается с нуля.


@dataclass(frozen=True)
class Diagnostic:
    position: int
    category: str
    message: str


class SyntaxIssue(Exception):
    def __init__(self, token, message):
        self.diagnostic = Diagnostic(token.position, "синтаксис", message)
        super().__init__(message)


def lex(fragment, offset):
    tokens, errors = [], []
    index = 0
    while index < len(fragment):
        char = fragment[index]
        position = offset + index
        if char.isspace():
            index += 1
            continue
        if char in OPERATORS:
            tokens.append(Token(char, char, position))
            index += 1
            continue
        if not (char.isalnum() or char == "_"):
            errors.append(Diagnostic(position, "лексика", f"недопустимый символ {char!r}"))
            index += 1
            continue

        start = index
        while index < len(fragment) and (fragment[index].isalnum() or fragment[index] == "_"):
            index += 1
        word = fragment[start:index]
        if IDENTIFIER.fullmatch(word):
            tokens.append(Token("ID", word, position))
            continue
        if char.isdecimal():
            prefix = word[1:2] if char == "0" else ""
            if prefix not in NUMBERS:
                errors.append(Diagnostic(position, "лексика", f"у числа {word!r} ожидается префикс 0q, 0o или 0x"))
                continue
            digits, base = NUMBERS[prefix]
            if len(word) == 2:
                errors.append(Diagnostic(position + 2, "лексика", f"после {word!r} нужна хотя бы одна цифра"))
                continue
            for digit_index, digit in enumerate(word[2:], start=2):
                if digit not in digits:
                    errors.append(Diagnostic(position + digit_index, "лексика", f"цифра {digit!r} недопустима в {base} системе"))
                    break
            else:
                tokens.append(Token("NUM", word, position))
            continue
        errors.append(Diagnostic(position, "лексика", f"имя {word!r} должно содержать 1–2 латинские буквы"))

    tokens.append(Token("END", "", offset + len(fragment)))
    return tokens, errors


class Parser:
    def __init__(self, tokens):
        self.tokens = tokens
        self.index = 0

    @property
    def current(self):
        return self.tokens[self.index]

    def advance(self):
        self.index += 1

    def expression(self):
        """A: присваивание либо арифметическое выражение."""
        while self.current.kind == "ID":
            self.advance()
            if self.current.kind != "=":
                break  # B → M P, первый операнд ID уже прочитан.
            self.advance()  # B → = A. Хвостовой рекурсивный вызов заменён циклом.
        else:
            yield self.non_identifier_operand()

        yield self.product_tail()
        while self.current.kind in ("+", "-"):
            self.advance()
            yield self.unary()
            yield self.product_tail()

    def product_tail(self):
        """M: ноль или больше множителей."""
        while self.current.kind in ("*", "/"):
            self.advance()
            yield self.unary()

    def unary(self):
        """U: имя или операнд, начинающийся с другого символа."""
        if self.current.kind == "ID":
            self.advance()
        else:
            yield self.non_identifier_operand()

    def non_identifier_operand(self):
        """N: унарный знак, число или выражение в скобках."""
        while self.current.kind in ("+", "-"):
            self.advance()
            if self.current.kind == "ID":
                self.advance()
                return
        token = self.current
        if token.kind == "NUM":
            self.advance()
            return
        if token.kind == "(":
            self.advance()
            yield self.expression()
            if self.current.kind != ")":
                raise SyntaxIssue(self.current, self.expected("«)»"))
            self.advance()
            return
        raise SyntaxIssue(token, self.expected(OPERAND))

    def expected(self, what):
        found = repr(self.current.text) if self.current.text else "конец выражения"
        return f"ожидалось {what}, получено {found}"

    def parse(self):
        # Каждый yield — вызов процедуры спуска. Кадры хранятся в списке,
        # поэтому глубина вложенности не ограничена стеком вызовов Python.
        stack: list[Generator] = [self.expression()]
        while stack:
            try:
                child = next(stack[-1])
            except StopIteration:
                stack.pop()
            else:
                stack.append(child)

        if self.current.kind != "END":
            if self.current.kind == "=":
                message = "слева от «=» должно стоять одно имя без знака и скобок"
            else:
                message = self.expected("оператор или конец выражения")
            raise SyntaxIssue(self.current, message)


def analyze(source):
    """Вернуть диагностики и номера успешно разобранных выражений."""
    errors, accepted = [], []
    offset = 0
    for number, fragment in enumerate(source.split(";"), start=1):
        tokens, lexical_errors = lex(fragment, offset)
        if lexical_errors:
            errors.extend(lexical_errors)
        elif len(tokens) == 1:
            errors.append(Diagnostic(tokens[0].position, "синтаксис", "пустое выражение"))
        else:
            try:
                Parser(tokens).parse()
            except SyntaxIssue as issue:
                errors.append(issue.diagnostic)
            else:
                accepted.append(number)
        offset += len(fragment) + 1
    return errors, accepted


def print_result(source):
    errors, accepted = analyze(source)
    print("Rejected" if errors else "Accepted")
    if errors:
        line_starts = [0] + [index + 1 for index, char in enumerate(source) if char == "\n"]
        for error in errors:
            line = bisect_right(line_starts, error.position)
            column = error.position - line_starts[line - 1] + 1
            print(f"Строка {line}, позиция {column} ({error.category}): {error.message}")
    if errors and accepted:
        print("Корректные выражения после независимой проверки:", ", ".join(map(str, accepted)))
    return 1 if errors else 0


def main():
    cli = argparse.ArgumentParser(description="Практическая работа № 5, вариант 9. Язык 2.")
    mode = cli.add_mutually_exclusive_group()
    mode.add_argument("--file", type=Path, help="прочитать выражения из UTF-8 файла")
    mode.add_argument("--interactive", action="store_true", help="проверять ввод построчно")
    cli.add_argument("source", nargs="?", help="вся последовательность выражений")
    args = cli.parse_args()
    if args.source is not None and (args.file is not None or args.interactive):
        cli.error("выберите один источник входных данных")

    if args.interactive:
        print("Введите выражения через «;». Команда :exit завершает работу.")
        try:
            while (line := input("> ")) != ":exit":
                print_result(line)
        except (EOFError, KeyboardInterrupt):
            print()
        return 0

    try:
        if args.file is not None:
            source = args.file.read_text(encoding="utf-8-sig")
        elif args.source is None:
            source = sys.stdin.read().removeprefix("\ufeff")
        else:
            source = args.source
    except (OSError, UnicodeError) as error:
        print(f"Ошибка чтения входа: {error}", file=sys.stderr)
        return 2
    return print_result(source.replace("\r\n", "\n").replace("\r", "\n"))


if __name__ == "__main__":
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(errors="backslashreplace")
    sys.exit(main())
