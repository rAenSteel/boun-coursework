# overclocked - cmpe 230 project 2
# kitchen simulator with prep cook and plate stations  tick by tick
#
# input  from stdin  rule_prep rule_cook rule_plate and then the orders
#                    rule  is first or quick or turns-q
#                    order is id-arrival-prep-cook-plate
# output to stdout   prep timeline  cook timeline  plate timeline  serve times
#
# only linux syscalls are used  read write and exit  no c library
#
# registers used all over the program
#   r15  current tick t
#   r14  number of orders n
#   r13  orders that are not served yet
#   r12  station index s  0 prep  1 cook  2 plate
#   rbx  order index i
#   rax rcx rdx rsi rdi r8 r9 r10 r11 are scratch  any routine can change them
#   syscall itself changes rax rcx and r11
#   a routine that uses rbx or r12 pushes them first and pops them before ret

.section .data
# dish whose turn is over in a turns station
# step 1 of the next tick puts it at the back of the line
# one slot per station  -1 means nothing to move
requeue:        .quad -1, -1, -1

.section .bss
# every entry is a quad 8 bytes so all indexing uses scale 8
# station tables have 3 entries and order tables have 10 entries
inbuf:          .space 1024     # the input line
rule:           .space 24       # 0 first  1 quick  2 turns
quantum:        .space 24       # q of turns
last_ticket:    .space 24       # last ticket number given at the station
turn_used:      .space 24       # ticks the front dish used in its turn
chosen:         .space 24       # order the chef works on this tick  -1 idle
ids:            .space 80       # id letter of the order
at_station:     .space 80       # station the order is in  3 means served
entry_time:     .space 80       # tick it entered that station
ticket:         .space 80       # its place in the line of that station
serve_time:     .space 80       # tick it is served
work:           .space 240      # work[s*10 + i] is the remaning work of order i at station s
timeline:       .space 2112     # 3 lines of 704 bytes  line s starts at s*704
outbuf:         .space 128      # the serve times line

.section .text
.global _start

# main flow  every tick does the steps of section 2.5 in the pdf
_start:
    call    read_line               # read stdin into inbuf
    call    parse_line              # fill the tables  r14 = n
    mov     %r14, %r13              # nobody is served yet
    xor     %r15, %r15              # t = 0

tick_loop:
    cmp     $0, %r13
    je      sim_done                # everyone is served so t is now the number of ticks
    call    update_lines            # step 1 update queues
    call    work_stations           # step 2 and 3 select record and process
    call    finish_stations         # step 4 handle completions
    inc     %r15                    # step 5 advance time
    jmp     tick_loop

sim_done:
    call    print_output            # 3 timelines and the serve line
                                    # then we fall into the exit code below

##################################
# EXIT SYSCALL
##################################
.exit:
    mov     $60, %rax
    xor     %rdi, %rdi
    syscall


##################################
# read_line
# reads stdin into inbuf untill a newline or eof
# read can give the line in pieces so we keep calling it
# r8 = bytes we have so far
##################################
read_line:
    xor     %r8, %r8
read_again:
    mov     $0, %rax                # syscall 0 is read
    mov     $0, %rdi                # fd 0 is stdin
    lea     inbuf(%rip), %rsi
    add     %r8, %rsi               # new bytes go after the old ones
    mov     $1023, %rdx
    sub     %r8, %rdx               # free space  last byte is kept for the end mark
    syscall                         # rax = bytes read  rcx and r11 are lost here
    cmp     $0, %rax
    jle     read_done               # 0 is eof and negative is an error
    mov     %r8, %rcx               # rcx = index of the first new byte
    add     %rax, %r8
    lea     inbuf(%rip), %rsi
find_newline:
    cmp     %r8, %rcx
    je      no_newline              # checked all new bytes
    cmpb    $10, (%rsi,%rcx,1)      # 10 is newline
    je      read_done
    inc     %rcx
    jmp     find_newline
no_newline:
    cmp     $1023, %r8
    jl      read_again              # buffer is not full so read the rest
read_done:
    lea     inbuf(%rip), %rsi
    movb    $0, (%rsi,%r8,1)        # 0 after the last byte
    ret


##################################
# parse_line
# rsi walks over inbuf one char at a time
# first the 3 rules then the orders  tokens are seperated by spaces
# fields of an order are seperated by -
# out  r14 = number of orders
##################################
parse_line:
    push    %r12
    lea     inbuf(%rip), %rsi
    xor     %r12, %r12              # rule of station 0 first
rule_loop:
    call    skip_spaces
    lea     rule(%rip), %rdi
    movzbq  (%rsi), %rax            # first letter of the rule
    cmp     $70, %rax               # 70 is the first letter of first
    je      rule_first
    cmp     $81, %rax               # 81 is the first letter of quick
    je      rule_quick
    movq    $2, (%rdi,%r12,8)       # otherwise it is turns
    add     $6, %rsi                # jump over the word turns and the -
    call    read_num                # rax = q
    lea     quantum(%rip), %rdi
    mov     %rax, (%rdi,%r12,8)
    jmp     rule_next
rule_first:
    movq    $0, (%rdi,%r12,8)
    add     $5, %rsi                # jump over first
    jmp     rule_next
rule_quick:
    movq    $1, (%rdi,%r12,8)
    add     $5, %rsi                # jump over quick
rule_next:
    inc     %r12
    cmp     $3, %r12
    jl      rule_loop

    xor     %r14, %r14              # no orders yet
order_loop:
    cmp     $10, %r14
    je      parse_done              # there are at most 10 orders
    call    skip_spaces
    movzbq  (%rsi), %rax
    cmp     $65, %rax               # 65 is the smallest id letter
    jl      parse_done              # not a letter so the line is over
    cmp     $90, %rax               # 90 is the biggest id letter
    jg      parse_done
    lea     ids(%rip), %rdi
    mov     %rax, (%rdi,%r14,8)
    add     $2, %rsi                # the letter and the -
    call    read_num
    lea     entry_time(%rip), %rdi
    mov     %rax, (%rdi,%r14,8)     # arrival is the entry time of its first station
    lea     work(%rip), %rdi
    inc     %rsi                    # skip -
    call    read_num
    mov     %rax, (%rdi,%r14,8)     # prep work  row 0
    inc     %rsi
    call    read_num
    mov     %rax, 80(%rdi,%r14,8)   # cook work  row 1 starts 80 bytes later
    inc     %rsi
    call    read_num
    mov     %rax, 160(%rdi,%r14,8)  # plate work  row 2
    mov     %r14, %rax
    mov     $0, %rcx
    call    next_stage              # rcx = first station it needs
    lea     at_station(%rip), %rdi
    mov     %rcx, (%rdi,%r14,8)
    inc     %r14
    jmp     order_loop
parse_done:
    pop     %r12
    ret


##################################
# skip_spaces
# moves rsi over spaces
##################################
skip_spaces:
    cmpb    $32, (%rsi)             # 32 is space
    jne     skip_done
    inc     %rsi
    jmp     skip_spaces
skip_done:
    ret


##################################
# read_num
# in   rsi points to the first digit
# out  rax = the number  rsi points to the first char after it
# changes rcx
##################################
read_num:
    xor     %rax, %rax
num_loop:
    movzbq  (%rsi), %rcx
    cmp     $48, %rcx               # 48 is 0
    jl      num_done
    cmp     $57, %rcx               # 57 is 9
    jg      num_done
    imul    $10, %rax               # rax = rax * 10 + digit
    sub     $48, %rcx
    add     %rcx, %rax
    inc     %rsi
    jmp     num_loop
num_done:
    ret


##################################
# next_stage
# in   rax = order index  rcx = station to start from
# out  rcx = first station from there where the order has work  3 if none
# stations with 0 work are jumped over so this is how skipping works
# changes rdx r8
##################################
next_stage:
    cmp     $3, %rcx
    je      stage_done              # no stations left
    mov     %rcx, %rdx
    imul    $10, %rdx
    add     %rax, %rdx              # rdx = s*10 + i
    lea     work(%rip), %r8
    cmpq    $0, (%r8,%rdx,8)
    jne     stage_done              # it has work here
    inc     %rcx
    jmp     next_stage
stage_done:
    ret


##################################
# update_lines  step 1
# an order that enters a station at tick t gets the next ticket of that station
# we go in input order so orders of the same tick keep the input order
# after that the dish whose turn ended gets a ticket so it is at the back
##################################
update_lines:
    push    %rbx
    push    %r12
    xor     %rbx, %rbx
ul_order_loop:
    cmp     %r14, %rbx
    je      ul_turns
    lea     at_station(%rip), %r8
    mov     (%r8,%rbx,8), %rcx      # rcx = its station
    cmp     $3, %rcx
    je      ul_next                 # already served
    lea     entry_time(%rip), %r8
    cmp     %r15, (%r8,%rbx,8)
    jne     ul_next                 # does not enter now
    lea     last_ticket(%rip), %r8
    incq    (%r8,%rcx,8)
    mov     (%r8,%rcx,8), %rdx      # new ticket of that station
    lea     ticket(%rip), %r8
    mov     %rdx, (%r8,%rbx,8)
ul_next:
    inc     %rbx
    jmp     ul_order_loop
ul_turns:
    xor     %r12, %r12
ul_station_loop:
    lea     requeue(%rip), %r8
    mov     (%r8,%r12,8), %rbx      # dish to move or -1
    cmp     $-1, %rbx
    je      ul_station_next
    movq    $-1, (%r8,%r12,8)       # clear the slot
    lea     last_ticket(%rip), %r8
    incq    (%r8,%r12,8)
    mov     (%r8,%r12,8), %rdx
    lea     ticket(%rip), %r8
    mov     %rdx, (%r8,%rbx,8)      # biggest ticket means back of the line
ul_station_next:
    inc     %r12
    cmp     $3, %r12
    jl      ul_station_loop
    pop     %r12
    pop     %rbx
    ret


##################################
# work_stations  step 2 and 3
# for each station pick an order  write its id or a dot to the timeline
# and take one unit from its remaining work
##################################
work_stations:
    push    %r12
    xor     %r12, %r12
ws_loop:
    call    choose_order            # rax = order or -1
    lea     chosen(%rip), %r8
    mov     %rax, (%r8,%r12,8)      # step 4 needs it
    mov     %r12, %rdi
    imul    $704, %rdi
    add     %r15, %rdi
    lea     timeline(%rip), %r8
    add     %r8, %rdi               # rdi = timeline + s*704 + t
    cmp     $-1, %rax
    je      ws_idle
    lea     ids(%rip), %r8
    mov     (%r8,%rax,8), %rdx
    movb    %dl, (%rdi)             # id of the dish
    mov     %r12, %rdx
    imul    $10, %rdx
    add     %rax, %rdx              # rdx = s*10 + i
    lea     work(%rip), %r8
    decq    (%r8,%rdx,8)            # one tick of work is done
    jmp     ws_next
ws_idle:
    movb    $46, (%rdi)             # 46 is a dot  the chef is idle
ws_next:
    inc     %r12
    cmp     $3, %r12
    jl      ws_loop
    pop     %r12
    ret


##################################
# choose_order  step 2 for station r12
# an order waits here if at_station == s and entry_time <= t
# every waiting order gets a key and the smallest key wins
#   first  key = entry time
#   quick  key = work * 1024 + entry time  so work counts first and entry only breaks ties
#   turns  key = ticket  the smallest ticket is the front of the line
# we scan in input order and only take a smaller key
# so on equal keys the order listed first in the input stays
# first needs no lock becuase a dish that comes later always has a later entry time
# out  rax = order index or -1
# changes rcx rdx r8 r9 r10
##################################
choose_order:
    push    %rbx
    mov     $-1, %rax               # nothing found yet
    xor     %rbx, %rbx
co_loop:
    cmp     %r14, %rbx
    je      co_done
    lea     at_station(%rip), %r8
    cmp     %r12, (%r8,%rbx,8)
    jne     co_next                 # it is at another station
    lea     entry_time(%rip), %r8
    mov     (%r8,%rbx,8), %rcx      # rcx = entry time
    cmp     %r15, %rcx
    jg      co_next                 # not arrived yet
    lea     rule(%rip), %r8
    mov     (%r8,%r12,8), %r10      # r10 = rule of this station
    cmp     $0, %r10
    je      co_key_first
    cmp     $1, %r10
    je      co_key_quick
    lea     ticket(%rip), %r8       # turns
    mov     (%r8,%rbx,8), %rdx
    jmp     co_compare
co_key_first:
    mov     %rcx, %rdx
    jmp     co_compare
co_key_quick:
    mov     %r12, %rdx
    imul    $10, %rdx
    add     %rbx, %rdx              # rdx = s*10 + i
    lea     work(%rip), %r8
    mov     (%r8,%rdx,8), %rdx      # remaining work
    imul    $1024, %rdx             # entry time is always below 1024
    add     %rcx, %rdx
co_compare:
    cmp     $-1, %rax
    je      co_take                 # first waiting order we see
    cmp     %r9, %rdx
    jge     co_next                 # not smaller so keep the old one
co_take:
    mov     %rbx, %rax              # new best order
    mov     %rdx, %r9               # and its key
co_next:
    inc     %rbx
    jmp     co_loop
co_done:
    pop     %rbx
    ret


##################################
# finish_stations  step 4
# a dish with no work left leaves the station
# it enters its next station at t+1 or it is served at t+1
# turns counts the ticks of the front dish and after q ticks the dish
# goes to requeue so step 1 of the next tick puts it at the back
##################################
finish_stations:
    push    %rbx
    push    %r12
    xor     %r12, %r12
fs_loop:
    lea     chosen(%rip), %r8
    mov     (%r8,%r12,8), %rbx      # rbx = order or -1
    cmp     $-1, %rbx
    je      fs_next                 # the chef was idle
    lea     rule(%rip), %r8
    cmpq    $2, (%r8,%r12,8)
    jne     fs_check
    lea     turn_used(%rip), %r8
    incq    (%r8,%r12,8)            # one more tick in this turn
fs_check:
    mov     %r12, %rdx
    imul    $10, %rdx
    add     %rbx, %rdx
    lea     work(%rip), %r8
    cmpq    $0, (%r8,%rdx,8)
    jne     fs_not_done
    lea     turn_used(%rip), %r8    # station is done for this dish
    movq    $0, (%r8,%r12,8)        # next dish starts a new turn
    mov     %rbx, %rax
    mov     %r12, %rcx
    inc     %rcx                    # look from the next station
    call    next_stage              # rcx = next station or 3
    lea     at_station(%rip), %r8
    mov     %rcx, (%r8,%rbx,8)
    mov     %r15, %rdx
    inc     %rdx                    # rdx = t + 1
    cmp     $3, %rcx
    je      fs_served
    lea     entry_time(%rip), %r8
    mov     %rdx, (%r8,%rbx,8)      # enters the next station at t+1
    jmp     fs_next
fs_served:
    lea     serve_time(%rip), %r8
    mov     %rdx, (%r8,%rbx,8)      # served at t+1
    dec     %r13
    jmp     fs_next
fs_not_done:
    lea     rule(%rip), %r8
    cmpq    $2, (%r8,%r12,8)
    jne     fs_next                 # only turns has turns
    lea     turn_used(%rip), %r8
    mov     (%r8,%r12,8), %rdx
    lea     quantum(%rip), %r9
    cmp     (%r9,%r12,8), %rdx
    jne     fs_next                 # the turn is not over
    movq    $0, (%r8,%r12,8)
    lea     requeue(%rip), %r8
    mov     %rbx, (%r8,%r12,8)      # back of the line at the next tick
fs_next:
    inc     %r12
    cmp     $3, %r12
    jl      fs_loop
    pop     %r12
    pop     %rbx
    ret


##################################
# print_output
# puts a newline at the end of each timeline and writes it
# then builds the id=time pairs in outbuf in input order
##################################
print_output:
    push    %rbx
    push    %r12
    xor     %r12, %r12
po_line_loop:
    mov     %r12, %rsi
    imul    $704, %rsi
    lea     timeline(%rip), %r8
    add     %r8, %rsi               # rsi = start of line s
    movb    $10, (%rsi,%r15,1)      # newline after the last tick
    mov     %r15, %rdx
    inc     %rdx                    # lenght is ticks + 1 for the newline
    call    print_buf
    inc     %r12
    cmp     $3, %r12
    jl      po_line_loop

    lea     outbuf(%rip), %rdi
    xor     %rbx, %rbx
po_serve_loop:
    cmp     %r14, %rbx
    je      po_serve_done
    cmp     $0, %rbx
    je      po_no_space             # no space before the first pair
    movb    $32, (%rdi)
    inc     %rdi
po_no_space:
    lea     ids(%rip), %r8
    mov     (%r8,%rbx,8), %rax
    movb    %al, (%rdi)             # the id
    movb    $61, 1(%rdi)            # 61 is =
    add     $2, %rdi
    lea     serve_time(%rip), %r8
    mov     (%r8,%rbx,8), %rax
    call    put_num                 # the time in decimal  rdi moves on
    inc     %rbx
    jmp     po_serve_loop
po_serve_done:
    movb    $10, (%rdi)
    inc     %rdi
    lea     outbuf(%rip), %rsi
    mov     %rdi, %rdx
    sub     %rsi, %rdx              # length = end - start
    call    print_buf
    pop     %r12
    pop     %rbx
    ret


##################################
# put_num  our integer to ascii routine
# in   rax = number  rdi = where to write
# out  rdi points after the last digit
# div gives the digits from the right so we push them
# and pop them back in the right order  no leading zeros
# changes rax rcx rdx r8
##################################
put_num:
    mov     $10, %rcx
    xor     %r8, %r8                # digit count
pn_div_loop:
    xor     %rdx, %rdx              # div divides rdx and rax together so rdx must be 0
    div     %rcx                    # rax = rax / 10  rdx = rax % 10
    add     $48, %rdx               # digit to char
    push    %rdx
    inc     %r8
    cmp     $0, %rax
    jne     pn_div_loop
pn_write_loop:
    pop     %rdx
    movb    %dl, (%rdi)
    inc     %rdi
    dec     %r8
    jne     pn_write_loop
    ret


##################################
# print_buf
# in   rsi = buffer  rdx = number of bytes
# write can write less than we ask so we loop
# changes rax rcx rdx rsi rdi r11
##################################
print_buf:
    cmp     $0, %rdx
    jle     pb_done
    mov     $1, %rax                # syscall 1 is write
    mov     $1, %rdi                # fd 1 is stdout
    syscall                         # rax = bytes written
    cmp     $0, %rax
    jle     pb_done                 # error so stop
    add     %rax, %rsi
    sub     %rax, %rdx
    jmp     print_buf
pb_done:
    ret
